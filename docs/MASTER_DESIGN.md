# Starhaven — master design

Legend: ✅ implemented · 🛠 planned. This file states the vision and the Stage 1 design; `PROGRESS.md` says what is
actually built and tested.

## Vision
A lone astronaut's open-ended space survival adventure inspired by Subnautica's atmosphere. Start in an ordinary
Overworld, build a fabricator, a spacesuit and a spacecraft, land on the Moon, survive on limited oxygen, scan what you
find, and build a bright, pressurised habitat that feels like home. Later: orbital stations, more planets, more systems.
No story, no ending, no boss. Technology supports the adventure; it is never a factory simulator.

Pillars (in priority order): intuitive gameplay · atmospheric exploration · satisfying habitat building · meaningful
spacecraft progression · challenging but understandable survival · planetary discovery · orbital stations · science.

## Stage 1 — the first playable loop
Earth survival → **Fabricator** → spacesuit + oxygen tanks + scanner + habitat builder → **Fuel Refinery** (coal →
rocket fuel, powered by solar panels) → **Skylark shuttle** (assembled from fabricated parts) → cockpit navigation →
launch, transit and automatic landing on the **Moon** → explore on suit oxygen, scan, mine titanium (ilmenite) and
lunar ice → build a small **habitat** (room, corridor, airlock, observation dome) with **solar power, a battery and an
oxygen generator** → breathe inside, refill tanks → refuel (lunar ice → fuel) → fly home → save/reload.

### Systems
| System | Design (Stage 1) |
|---|---|
| Oxygen | *(Superseded in Stage 4 by finite oxygen, see below.)* Spacesuit (4 pieces) has a 45 s built-in supply; Oxygen Tanks in your inventory add 90 s each (High-Capacity 180 s). Breathable places (Earth, a pressurised habitat, the shuttle cockpit) refill them. HUD bar with seconds; warnings at 30 s and 10 s; vacuum without a suit or with empty tanks damages you, with a message saying why. |
| Fabricator | One block, categories (Tools, Equipment, Electronics, Habitat, Survival, Spacecraft). Lists every recipe with ingredients you have/miss, a description and unlock conditions; crafts straight from your inventory. |
| Scanner & PDA | Hold right-click on a block/creature for ~1.5 s to scan. Discoveries fill the PDA (also: survival guide, blueprints, planets, navigation). A few discoveries unlock optional better recipes. |
| Power | Solar panels (sunlight × planet factor), batteries, consumers. Everything that touches forms one grid (habitat hulls and power cables conduct). Every power block shows generation / use / storage. |
| Habitat | Habitat Builder tool: pick a module, see a live preview (green/red with the reason), snap to ports, place; sneak-use to deconstruct for a full refund. Modules: Room, Corridor, Airlock, Observation Dome. Pressurised when intact, airlock not open on both sides, and the habitat has oxygen. |
| Spacecraft | Skylark shuttle: cockpit seat, cargo hold (18), fuel tank (1,000), landing legs, engine plumes. Cockpit screen: destinations with fuel cost, return warning, Launch. Launch → ascent → transit overlay → automatic descent and landing. |
| Fuel | Fuel Refinery: coal/charcoal (Earth) or lunar ice (Moon) + power → Fuel Canisters (100 each). Earth → Moon 600, Moon → Earth 300. |
| Moon | Own dimension: craters, maria (dark basalt plains) and highlands, black starry sky with Earth, 1/6 gravity (high jumps, soft falls), vacuum. Resources: regolith (→ glass), ilmenite (→ titanium), lunar ice (crater floors; → fuel and oxygen). |
| Guidance | Context hints the first time something matters (first iron, entering vacuum, low oxygen, holding the builder…), shown on screen and kept in the PDA. |
| Recovery | Emergency Recovery Beacon returns you home if stranded; lunar ice makes return fuel; the shuttle never disappears. |

## Stage 2 — orbital living (✅ implemented, see PROGRESS.md)
Moon sites and research → orbital station → docks and fuel depots → Kestrel → Wayfarer you can walk inside.
| System | Design |
|---|---|
| Orbits | Earth orbit and lunar orbit: zero gravity outside modules, gravity plating inside, always sunlit (solar ×1.4/×1.5), the planet below in the sky. |
| Stations | Orbital Station Kit in a shuttle's hold → "New station" in Navigation → a 15×15 core deck with a docking port. Build rooms, power, air with the Habitat Builder. Named, persistent, listed in navigation. |
| Docks & fuel | Docking Port: automatic arrival pad; Fuel Storage Tanks within 8 blocks form a depot (refuel / return fuel); charges vessels from the grid. |
| Spacecraft | Skylark (cheap hops), Kestrel exploration shuttle (2,400 fuel, −20% fuel use, 27 cargo, 3 upgrade slots), Wayfarer deep-space vessel (walkable interior, 6,000 fuel, 60,000 E battery, 4 slots, built in orbit). Hull integrity wears on launches; Repair Kits and Shipyard overhauls. |
| Upgrades | Fuel Pod, Efficient Engine, Cargo Pod, Heat Shield, Battery Pack — fitted at a Shipyard Console. |
| Navigation | Map of the Earth–Moon system, destinations per place with distance, time, fuel now/cost/after, environment, depot fuel and the reason a destination is unavailable. |
| Habitats | + Large Room, Glass Corridor, Corner, T-junction, Four-way, Vertical Connector, Greenhouse, Foundation Deck; R rotates; furniture (bunk, locker, chair, table, wall lamp, status display); Hydroponic Trays. |
| Exploration | Seeded lunar sites (crashed probe, abandoned rover, research outpost, anorthosite outcrop) with terminals holding research data; telescope in orbit. |
| Research | Research Station analyses samples → Orbital Construction, Lunar Geology, Rover Systems, Life Support, Deep-Space Navigation. Orbital Crystallizer grows Photonic Crystals (orbit only). |
| Survival | Suit modules (Oxygen Reserve, Thermal Lining, Radiation Shielding, Maneuvering Unit, Helmet Lamp), crater cold, orbital radiation, suit tether. |
| Audio | Original synthesized effects and six ambient tracks (Moon, orbit, vessel, transit). |

## Stage 3 — Mars, planetary vehicles, exploration (✅ implemented, see PROGRESS.md)
Deep-space research and a Heat Shield → the long trip to Mars → a base under a butterscotch sky that makes its own
water and fuel → a rover and an exosuit to range far from it → abandoned sites, beacons and a map → a station in Mars
orbit and the way home.
| System | Design |
|---|---|
| Mars | Own seeded dimension, 0.38 g (long jumps, softer falls), unbreathable, cold at night and always on the polar cap (suit heaters double oxygen use; Thermal Lining removes it), mild radiation. Six regions: plains, canyons (layered walls, ice), highlands (hematite), polar cap (ice, cold), volcanic fields (warm, basalt and cinder), dust basins (clay). Butterscotch sky by day, blue sunsets, Phobos, Deimos and Earth at night. |
| Dust storms | Announced 90 s ahead, last 4–6 minutes, then 25–45 minutes of calm. Dust closes in, solar output drops to 20 %, oxygen use outdoors ×1.5, rovers slow down. Habitats, vehicles, shelters and ships are safe. |
| Travel | Needs Deep-Space Navigation; landing needs a Heat Shield. Earth orbit → Mars 3,000 base fuel (a Kestrel with an Efficient Engine pays 1,920), 20 s transit; Mars → Mars orbit cheap; navigation always shows the way-home cost. Stations can be founded in Mars orbit. |
| Resources | Hematite (iron; concretions for research), subsurface and polar ice (water), ferric clay (Ceramic Composite), dust (glass), basalt. |
| Base | Water Extractor (ice within 4 sideways / 8 down → water), Atmospheric Processor (open sky + water + power → fuel canisters or a tank), Fuel Cell Generator (backup power from fuel), Battery Bank, Hydroponic Trays take water canisters, Lab Bench and Equipment Rack. |
| Vehicles | Pathfinder Rover (drive with WASD, sealed cab, headlights, 18–27 cargo, climbs a block) and Strider Exosuit (walks where you look, steps up blocks, mining bonus, Drill Arm sends ore to storage, Jump Jets). Battery shown on the HUD; Vehicle Charging Pads draw from the grid; Garage Console for upgrades and packing into a crate that fits a ship's hold. |
| Exploration | Seeded abandoned sites (survey station, mining rig, cargo lander, unfinished habitat, buried lab) with data terminals; Survey Beacons (named, coloured) on a compass strip and the PDA map; Resource Detector (24 blocks; advanced 48); Emergency Shelter Pack (5×5 inflatable refuge with 5 minutes of air); Jetpack suit module. |
| Research | Martian Geology, Water Prospecting, Atmospheric Chemistry, Vehicle Logistics, Exosuit Engineering — each from one kind of Martian find. |
| Audio | 13 new effects and three Mars tracks (surface, storm, habitat). |

## Stage 3.5 — skies worth stopping for (✅ implemented)
Every destination has its own sky, described by a profile and drawn by one renderer. Visual beauty first, realism
optional.
| Place | Identity |
|---|---|
| Moon | Black sky with stars even by day, a bright galactic band, a large Earth over the horizon (clouds, city lights on the night side, phases); a few days in every sixteen the Earth eclipses the Sun and glows with a red ring. |
| Mars | Dusty rose sky fading to pale butterscotch, thin cirrus, a small white Sun with a cold blue glow at sunrise and sunset, Phobos racing across and Deimos drifting (both larger than life), Earth as a blue evening star, meteor showers every fifth night, rare auroras; storms swallow all of it. |
| Earth orbit | The Earth as a huge globe beside and below the station (oceans, continents, cloud systems, blue limb, city lights at night), the Moon above, violet and rose nebulae. |
| Lunar orbit | The cratered Moon below, a big blue Earth with phases, teal nebula. |
| Mars orbit | Rust-red Mars with a dusty limb, Phobos close by, Deimos, a distant ringed giant (artistic licence), rose nebula. |
| Between worlds | The densest starfield, the whole galactic band and three nebulae. |
Future planets add a profile: gradient, clouds, stars, galaxy, nebulae, sun colour, any number of planets/moons with
rings, clouds, atmospheres and night lights, meteors, auroras and a storm tint.

## Stage 4 — the solar system (✅ implemented, see PROGRESS.md; 4G deferred)
Finite oxygen everywhere, then eight new places reached with long-range upgrades and research, each with its own
terrain, hazard, resource, abandoned site and sky.
| System | Design |
|---|---|
| Oxygen | Counted in O₂ units (1 unit = 1 second of breathing) and only ever moved: suits (5/10/20 min with Oxygen Reserve / Advanced Life Support), tanks, ship cabins (Skylark/Kestrel 60 min, Wayfarer 180 min), rover 30, exosuit 20, submersible 40. Made only by an Oxygen Generator (water + power; on Earth it compresses air) or a vessel's electrolyser (water + energy). Oxygen networks (hull, pipes, tanks, docks, charging pads) carry it; an Oxygen Distributor fills a habitat; a Suit Refill Station fills suits. Server-authoritative, configurable per server, synced to clients. |
| Data | Every saved store carries a data version; old worlds convert once, with `[migrate]` log lines (players keep their fraction of air, at least half; old craft get half a reservoir). |
| Destinations | Mercury (heat, ice in shadowed valleys), Venus (pressure, acid, lava fissures), the asteroid belt (floating rocks, iridium), Jupiter orbit (radiation belts), Europa (ice shell over a global ocean with vents), Saturn orbit (rings), Titan (methane lakes, haze, methane fuel), Enceladus (geysers). Each has an abandoned site with a research sample. |
| Routes | Fuel by log-distance between orbits; Thermal Shielding (inner planets), Deep-Space Drive (Jupiter, Saturn), Radiation Shielding (Jupiter system), Pressure Hull + Heat Shield (Venus surface). Staging through the belt or a giant's orbit. Navigation has a solar-system map. |
| Habitats | Plating per module: Insulation (hot/cold worlds), Radiation Lining (Jupiter system), Pressure Plating (Venus, under water). Airlocks pump out water. |
| Vehicles | Selkie Submersible: 3-D movement through water, battery, air, cargo, headlights, seven upgrades (battery, air, pressure hull, cargo, floodlights, sonar, efficient thrusters), rated depth. |
| Machines | Asteroid Drill (iridium), Methane Harvester (Titan fuel). |
| Skies | Pixel-art profiles for every new place (huge Sun on Mercury, Jupiter over Europa, the rings, Saturn over Titan's haze). |

## Stage 5 — The Frontier Update (✅ implemented, see PROGRESS.md and STAGE5_REPORT.md)
Every world earns a base, journeys take time, friends travel together, and the first other star is within reach.
| System | Design |
|---|---|
| Purpose per world | Environmental power (vents, geothermal, wind, geysers, tides) and four industry machines turning local resources into five materials (alloy, wafer, polymer, superconductor, energy cell). |
| Journeys | Destination-based and server-authoritative, but timed by distance (20 s … 20 min) through a transit lane you can sit in or walk around; paused while nobody aboard is online; faster with better engines. |
| Local flight | Arcade flight inside one dimension (G/L), fuel-limited, auto-landing on pads. |
| Together | Passengers (Kestrel, Condor dropship with 6 seats), crews (shared research, survey finds, crew pads), pad ownership and access. |
| Halcyon | A second star 40 ly away: Viridia (breathable, food), Neridia (ocean, fuel), Aetheris (sky islands, wind, crystal), Vulkar (lava, geothermal, rhenium); reached after the Deep-Space Relay and the Interstellar Navigation Array with a Wayfarer and the Interstellar Drive. |
| Life | 17 original species on a data-driven creature architecture (none hostile beyond a warning nip); 19 alien plants and crops. |
| Hazards | Jovian storms, Venus pressure by altitude, Enceladus geysers, allergenic spores, the Aetheris void. |
| Living | Honest habitat air (breathable from 30 %), a first-habitat guide, Elevator Pads, Space Rations, a 54-chapter PDA handbook. |
| Sense | Breathing, vacuum muffling, ambience and a continuous music director (31 tracks); an Overworld sky; an optional Iris shader pack. |

## Later stages (🛠, not started)
Ship hangars, an expedition cruiser, more species and plants (the Stage 5 target was 25–35 / 40–60), Uranus, Neptune,
Triton and Pluto. Stage 6 only when the user starts it.
