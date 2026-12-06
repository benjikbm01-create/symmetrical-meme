# Progress

Version **0.6.0-stage6** (Stage 5: 0.5.0-stage5 and the 0.5.1 hotfix, Stage 4: 0.4.0-stage4, Stage 1: 0.1.0-stage1, Stage 2: 0.2.0-stage2, Stage 3: 0.3.0-stage3, Stage 3.5: 0.3.5-stage3.5). ✅ = implemented and exercised by a test in `TESTING.md`;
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
- ✅ Recovery: Emergency Recovery Beacon (5 s channel → Earth spawn, shuttle stays put). **Retired in Stage 5**: kept
  registered, salvages into its parts, no recipe (DECISIONS 49).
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

## Stage 4 (0.4.0-stage4) — the solar system
| | Checkpoint | State |
|---|---|---|
| 4A | Audit; client/server separation checked (no client class in common code); data versions on every store, one-time migrations, world version record and downgrade warning; server config synced to clients; power-grid rebuild energy fix; fuel-cell off-by-one fix | ✅ |
| 4B | Finite oxygen: O₂ units; generator (water + power, Earth air intake), storage tanks, distributor, refill station, pipes; ship/vessel/vehicle reservoirs; suit tiers 5/10/20 min; oxygen candle; migration of old saves; HUD supply line | ✅ |
| 4C | Mercury (craters, scarps, shadowed valleys with ice, hollows, heat, a huge Sun) and Venus (overcast, tessera, shield volcanoes, lava fissures, sulfur, pressure, acid, heat, ambient wind) | ✅ |
| 4D | Asteroid belt: floating carbon/metal/ice asteroids, near-zero gravity, iridium, Asteroid Drill, prospector camps | ✅ |
| 4E | Jupiter orbit (stations, radiation belts, derelict station); Europa (ice plains, double ridges, chaos, cracks, ice caves, ocean, sea floor, vents, flooded lab); Selkie Submersible; underwater habitats | ✅ / see TESTING for what ran in a real client |
| 4F | Saturn orbit (rings, ring ice, buoy); Titan (haze, dunes, methane lakes, Methane Harvester → fuel); Enceladus (ice, tiger stripes, geysers, observatory) | ✅ |
| 4G | Uranus, Neptune, Triton, Pluto | 🛠 deferred (quality first; see NEXT_STEPS) |
| 4H | Ship upgrades (thermal, radiation, pressure hull, deep-space drive, oxygen tanks), route requirements, staging, habitat plating (insulation, radiation, pressure), 9 research topics, solar-system navigation map, 11 advancements, music for every place | ✅ |
| 4I | 39 GameTests; grand tour 80/80; Stage 1–3 loops under finite oxygen; migration of Stage 3 and 3.5 worlds (once only); production server with two real clients; Sodium + Iris; terrain generation 10–57 ms/chunk (Mars was 823); screenshots of every destination | ✅ (open: an intermittent dev-harness shutdown spin after phase 6, see TESTING.md) |

**New blocks**: Oxygen Pipe · Oxygen Storage Tank · Large Oxygen Storage Tank · Oxygen Distributor · Suit Refill
Station · Asteroid Drill · Methane Harvester · Mercurian Regolith/Rock · Hollows Crust · Impact Glass · Venusian
Regolith/Basalt · Sulfur Crust · Tessera Rock · Carbonaceous Rock · Nickel-Iron · Iridium Ore · Asteroid Ice · Europan
Ice/Frost · Chaos Ice · Ocean Silt · Vent Rock · Hydrothermal Vent · Vent Sulfide Ore · Ring Ice · Tholin Sand · Titan
Bedrock Ice · Ice Pebbles · Liquid Methane (no item) · Enceladus Snow/Ice · Tiger-Stripe Ice · Geyser Vent.

**New items**: Oxygen Candle · Suit Modules: Advanced Life Support, Pressure Layer · Ship Upgrades: Oxygen Tanks,
Thermal Shielding, Radiation Shielding, Pressure Hull, Deep-Space Drive · Raw Iridium · Iridium Ingot · Sulfur ·
Pressure Ceramic · Vent Minerals · eight research samples (Thermal Survey Data, Probe Telemetry, Mining Survey Log,
Magnetosphere Data, Ocean Samples, Ring Particle Data, Hydrocarbon Samples, Plume Crystal) · Habitat Insulation /
Radiation Lining / Pressure Plating · Selkie Submersible Kit · Packed Selkie Submersible · seven submersible upgrades.

**New places**: Mercury, Venus, the asteroid belt, Jupiter orbit, Europa (+ its ocean), Saturn orbit, Titan, Enceladus.

**Research** (sample → unlocks): Extreme Environments (Thermal Survey Data → Pressure Layer, Pressure Hull, Insulation) ·
Pressure Engineering (Probe Telemetry → Pressure Ceramic, Pressure Plating, Submersible) · Asteroid Mining (Mining
Survey Log → Asteroid Drill) · Deep-Space Propulsion (2 Raw Iridium → Deep-Space Drive, Radiation Shielding) · Jovian
Radiation (Magnetosphere Data → Radiation Lining) · Oceanography (Ocean Samples → submersible upgrades) · Ring Dynamics
(Ring Particle Data → iridium-wound storage tanks) · Hydrocarbon Chemistry (Hydrocarbon Samples → Methane Harvester) ·
Cryogenics (Plume Crystal → Advanced Life Support).

**Progression**: Mars → Thermal Shielding (Martian ceramics) → Mercury → Extreme Environments → Pressure Hull (needs
iridium from the belt) → Venus → Pressure Engineering → the Submersible. Mars orbit → asteroid belt (Kestrel range) →
iridium → Deep-Space Drive + Radiation Shielding → Jupiter orbit → Europa and its ocean; → Saturn orbit → Titan (fuel)
and Enceladus (Cryogenics → the 20-minute suit).

### Resource audit (every Stage 4 item obtainable in Survival)
| Item | Source |
|---|---|
| Raw Iridium | Iridium Ore in metallic asteroids (pickaxe, iron tier), or an Asteroid Drill |
| Sulfur | Sulfur Crust on Venus (surface patches and in basalt) |
| Pressure Ceramic | Fabricator (ceramic composite from Mars clay + sulfur + Venus basalt) |
| Vent Minerals | Vent Sulfide Ore around Europa's hydrothermal vents |
| Research samples | Terminal of each destination's abandoned site (one per 320-block cell, always one near the origin) |
| Ice Crystals | Asteroid Ice, Ring Ice, Polar Ice in Mercury's valleys (plus the Moon and Mars) |
| Fuel Canisters | Methane Harvester on Titan (as well as the Stage 1–3 refineries and the Atmospheric Processor) |
| Oxygen | Oxygen Generators (water + power; Earth: air + power), Wayfarer electrolyser, Oxygen Candles (crafted) |
| Upgrades, modules, machines, kits | Fabricator blueprints (research-gated as listed above) |

## Stage 5 (0.5.0-stage5) — The Frontier Update
| | Checkpoint | State |
|---|---|---|
| 5A | Recovery Beacon retired (salvage); honest habitat air states (breathable from 30 %); a guided first-habitat chain (7 hints + advancements); planetary power (Vent, Geothermal, Wind, Geyser Tap) and industry (Arc Furnace, Regolith Processor, Atmospheric Collector, Cryo Condenser) with five new materials | ✅ |
| 5B | Timed journeys through a transit lane (20 s … 20 min, paused while nobody aboard is online); local arcade flight (G/L, fuel, auto-landing on pads); passengers (Kestrel 2, Condor 6 seats); Condor dropship; crews (shared research, survey finds, crew pads); pad ownership and access; "bring it onto the pad"; Orbital Survey Scanner; landing-pad blocks; Ion Drive | ✅ |
| 5C | Europa wildlife on a reusable creature architecture: Frostglint, Ventshell Grazer, Lantern Bell, Ribbonjaw, Veilwhale (scannable, natural spawning under the ice, no unloaded wildlife) | ✅ (details `CREATURES.md`) |
| 5D | The Halcyon system: Halcyon orbit + Viridia (breathable), Neridia (ocean, the fuel stop), Aetheris (floating islands, wind, crystal), Vulkar (volcanic, geothermal, rhenium); 19 plants, 16 terrain/resource blocks, survey-probe wrecks, Halcyon Survey research, Tidal Generator | ✅ |
| 5D+ | Halcyon wildlife | see the section below |
| 5E | Elevator Pads, Space Rations; capstones: Deep-Space Relay, Interstellar Navigation Array, Interstellar Drive; the 20-minute jump to Halcyon | ✅ — ship hangars and an expedition cruiser 🛠 not done (DECISIONS 51) |
| 5F | Dynamic hazards: Jovian radiation storms, Venus pressure by altitude, Enceladus geysers | ✅ |
| 5G | Audio (breathing, vacuum muffling, ambience, music director, 31 tracks / 88 min, audio settings); Starhaven Shaders (Iris, Low/Balanced/Ultra, separate ZIP); Overworld sky (lit Moon with real phases, Milky Way, planets); PDA handbook (54 chapters) | ✅ (audio never heard here; shaders tested on software rendering only) |
| 5H | Tests, migration, docs, release | ✅ see TESTING.md |

**Stage 5 addition — everyday-resource ores** ✅: every world (not the orbits) has one or two ordinary ores in its own
rock, dropping the vanilla item — Moon iron/copper, Mars copper/redstone, Mercury gold/iron, Venus gold/redstone, belt
diamond (carbonaceous rock)/gold (nickel-iron), Europa lapis/copper (sea-floor vent rock), Titan coal, Enceladus emerald,
Viridia coal/emerald, Neridia lapis/copper, Aetheris diamond (in the islands), Vulkar gold/redstone. 21 blocks, vanilla
loot/XP/tool tiers/tags, original textures (`docs/art/contact_sheet_ores.png`), handbook lines; ids in
`STAGE5_CONTENT.md`. Generated only in new chunks (no migration).

**Fixes from play feedback**: Shipyard module list scrolls with tooltips; navigation map without overlaps, with gas-giant
and station hints; docking ports see ships beside the pad; Selkie steering deadzone + gradient, true neutral buoyancy
(floats up with a dead battery); untranslated keys checked by `tools/check/check_lang.py`.

**Bugs found and fixed in Stage 5 testing**: Battery Banks / Fuel Cells / Water Extractors / Atmospheric Processors
never conducted power (a row of banks was not one grid, since Stage 3); a destination's origin site was never built
when it fell at negative coordinates (Stage 4); the unlit side of planets showed as black discs in daylit skies;
Mercury habitats needed Jupiter-only radiation lining; orbital research sites beyond the suit tether were unreachable
(a parked ship now anchors the tether); stale text (oxygen tank, torso, station kit, unlock lists, Kestrel seats).

**New blocks**: Hydrothermal Vent Generator · Geothermal Generator · Wind Turbine · Geyser Tap · Arc Furnace · Regolith
Processor · Atmospheric Collector · Cryo Condenser · Orbital Survey Scanner · Landing Pad · Landing Pad Marking · Landing
Light · Elevator Pad · Deep-Space Relay · Interstellar Navigation Array · Tidal Generator · Halcyon terrain and plants
(see `STAGE5_CONTENT.md`).

**New items**: Conductive Alloy · Photovoltaic Wafer · Advanced Polymer · Superconductor · Energy Cell · Ion Drive ·
Interstellar Drive · Space Ration · Sunpod (+ seeds) · Threadleaf Fibre (+ seeds) · Abyssal Nodule · Aether Crystal ·
Raw Rhenium · Rhenium Ingot · Survey Probe Log.

**New entities**: Condor dropship · Frostglint · Ventshell Grazer · Lantern Bell · Ribbonjaw · Veilwhale.

**New places**: Halcyon orbit, Viridia, Neridia, Aetheris, Vulkar.

## Stage 6 (0.6.0-stage6) — The Deep Space Update
| | Checkpoint | State |
|---|---|---|
| 6A | Audit of the Stage 5 build (`STAGE6_AUDIT.md`), star table (`Planets.Star`: Sol, Halcyon, Elysian, Obsidian, Nyx), route research per star, version bump | ✅ |
| 6B/6C | **The Odyssey**: Flagship Yard + six components (co-operative stages, build only while someone is near), one `VesselRecord` authority, a handcrafted two-deck interior 63 × 19 × 120 (26 room ids, 12 berths, 3 hangar bays, 4 lifts, 11 deck-map terminals), reactor, life support, power and oxygen taps, roles, berths and lockers, bridge with departure check, journeys that wait for someone aboard, hangar bays with assisted docking and bay service, exterior model (219 boxes) | ✅ (`ODYSSEY_GUIDE.md`, `STAGE6_ODYSSEY_INTERIOR.md`) |
| 6D | Galaxy map + Deep-Space Observatory (routes to Elysian, Obsidian, Nyx); Fusion Drive, Fold Drive Mk II, engine page, multi-stop route plans | ✅ (`STAGE6_GALAXY.md`, `STAGE6_PROPULSION.md`) |
| 6E | **Elysian**: orbit + Zephyria (layered sky world), Aurora (breathable glowing forest), Pelagia (tropical ocean); 10 species, 18 plants, 3 research | ✅ (`STAGE6_ELYSIAN.md`) |
| 6F | **Obsidian**: orbit + Ferrus (metal, Deep Drill), Tempest (storms, Lightning Harvester), Infernum (fissures, radiant heat, Fissure Tap); 6 species, 9 plants, 3 research | ✅ (`STAGE6_OBSIDIAN.md`) |
| 6G | **Nyx**: orbit + Noctis (eternal dusk, living light), Glacius (ice, Deep Cryo Plant, deep cold), Umbra (gravity wells, Gravimetric Generator); 7 species, 12 plants, 3 research | ✅ (`STAGE6_NYX.md`) |
| 6H | **Deep space**: Outer Belt Graveyard (freighter Brightwater, survey ship Lantern), Threshold Station, the ark Amaranth, the Ember Nebula, the black hole Erebus; hazards, four anomalies, Nebula Gas Collector, Horizon Array, 5 research, discovery by observatory surveys | ✅ (`STAGE6_DEEPSPACE.md`) |
| 6I | Infrastructure: Fusion Reactor, transportation hubs (Odyssey mooring, station service), four long science projects, planetary-purposes audit | ✅ (`STAGE6_INFRA.md`, `PLANETARY_PURPOSES.md`) |
| 6J | Journey sky (the place left recedes, the destination grows, star streaks between stars), Stage 6 audio (60 events, 10 music tracks), shader profiles for every new dimension, Distant Horizons support in the shader pack, full release testing, production packages | ✅ (`TESTING.md`, `STAGE6_REPORT.md`) |

**Counts** (from the registries of the built game, `registry-ids.txt`, against 0.5.1): 186 new blocks (163 with an item),
56 new non-block items, 24 new entities (the Odyssey and 23 species), 17 new dimensions (36 Starhaven places in all),
60 new sound events (213 in all), 10 new music tracks (41, 121 min), 51 new advancements (86), 48 new hint cards (135),
1,859 new translation keys (3,836). Every id of 0.1.0 … 0.5.1 is still registered (`tools/check/check_ids.py`).

**Fixes in the 6J release round** (found by the release tests): a broken Battery Bank lost its stored charge (its loot
table never copied it, since Stage 3); Infernum generated diamond ore at 16.6 blocks a chunk, beyond the world-ore
rarity guard (now 8.4); the shader ZIP mapped none of the 17 Stage 6 dimensions (they fell back to the Overworld look);
the ore world check's single long server tick hit the watchdog with 30 worlds (harness: watchdog off, as for every other
world check).

**Progression** (`ProgressionGameTests`): all 475 survival items obtainable from a fresh survival start; the Odyssey,
every star's route and every deep-space place are reached; nothing of a Stage 6 world is needed for the Odyssey or the
routes (no circularity). Eight registered items are not survival items by design (the retired Recovery Beacon, the
Odyssey's four protected structure blocks, three natural fixtures: DECISIONS 69).

## Stage 7 player request: radiation removed (2026-12-06)
| Part | What | Status |
|---|---|---|
| Mechanic | No radiation dose, sickness, HUD line or PDA gauge anywhere; no radiation hazard on Mercury, Mars, Jupiter orbit, Europa, Threshold Station, Erebus or orbits; the Jupiter system needs no shielding (DECISIONS 110) | ✅ |
| Retired gear | Suit Module and Ship Upgrade: Radiation Shielding, Habitat Radiation Lining, Radiation Ward potions/effect: ids kept, no recipe or brew, salvage on use, installed suit modules refunded, carried potions converted (DECISIONS 111) | ✅ |
| Research | `research_jovian_radiation` shown as "Jovian Magnetosphere", unlocks the Jovian Energy Cell; Earth observation knowledge only | ✅ |
| Events | Jovian radiation storms removed (112); solar flares only trip solar panels (113); the cracked reactor core is decoration (114) | ✅ |
| Saves | Player data version 8: the old dose is ignored, a one-time migration converts radiation gear and logs `[migrate]` | ✅ |

The history above still describes radiation as it was when each stage shipped.

## Known limitations
- Moon craters follow a fixed layout, identical in every world (not seeded).
- No camera shake or countdown on launch.
- The Moon shares Earth's day/night cycle (solar panels stop at night; batteries carry you through); orbits are
  always sunlit.
- Destinations: Earth, Earth orbit, Moon, lunar orbit, Mars, Mars orbit, Mercury, Venus, the asteroid belt, Jupiter
  orbit, Europa, Saturn orbit, Titan, Enceladus; Halcyon (orbit, Viridia, Neridia, Aetheris, Vulkar); Elysian, Obsidian
  and Nyx (an orbit and three worlds each); five deep-space places. Uranus, Neptune, Triton and Pluto are not in the game.
- The Odyssey never lands and travels only between orbits; its hangar bays take shuttles up to 7 (bay 1) or 4 blocks wide.
- Five stars can be reached (Sol, Halcyon, Elysian, Obsidian, Nyx).
- Europa and the outer moons get almost no sunlight: bases there run on Fuel Cells, Vent Generators (Europa's sea
  floor) or Geyser Taps (Enceladus).
- Asteroids are generated as rounded rocks; ships "land" on the top of the nearest one (no zero-g docking to rocks).
- Liquid methane is a still block, not a flowing fluid; you wade, you do not swim.
- No Vehicle Bay habitat module (dropped, see DECISIONS 31): the garage is a Garage Console plus Charging Pads.
- Vehicles are driven by the client (like boats); a lagging client can briefly see a vehicle stutter.
- Martian days have the same length as Earth days.
- New Mars terrain applies to newly generated chunks; in a Stage 3 world, old and new ground can meet in a visible seam.
- The Overworld sky is Starhaven's (switch off with `client.overworld_sky=0`).
- The Kestrel has no walkable interior (by design); only the Wayfarer does.
- Stations in lunar orbit work the same as in Earth orbit; the telescope's survey is their only unique use so far.
