# Planetary purposes — what every destination is for (Stage 6I audit)

Workstream **Infrastructure** (checkpoint 6I), brief §85–87 and §149. One row per destination, listing only what is
**implemented** (checked in the code on 2026-12-02, branch `stage6-infra` from `claude/bold-maxwell-qebtye` d4ce9de).
Sunlight is `Planet.sunlight` (Earth surface = 100; a Solar Panel gives 10 E/t × sunlight / 100 under open sky).
"Research" is the sample a destination's sites hold (`science.Research`). ✅ = in the game; **6I** marks what this
workstream added so the place stays useful; ⚠ marks a destination whose long-term purpose is still weak.

Sources: `world/Planets`, `industry/EnvironmentGenerator`, `industry/IndustryMachine`, `machine/*`,
`destination/*`, `obsidian/*`, `nyx/*`, `elysian/*`, `halcyon/*`, `fabricator/FabricatorRecipes`, `science/Research`,
`tools/data/vanilla_ores.py`, the Stage 4–6 content contracts.

## The Sun's system

| destination | main resources | permanent base advantage | specialised production | power | exploration / science | long-term use |
|---|---|---|---|---|---|---|
| **Earth** | everything vanilla; breathable air | home: breathable, food, wood, every vanilla resource; oxygen generator takes Earth air | Fuel Refinery (coal/charcoal/ice → fuel); all early machines | solar 10 E/t, wind, tidal (a third of Neridia's) | — | ✅ strong (supplies; route-planner fuel source) |
| **Earth orbit** | none (empty space) | stations: Orbital Crystallizer (zero-g only), Shipyard, Flagship Yard, Deep-Space Observatory | Photonic Crystals (crystallizer), ships, the Odyssey | solar ×1.4 | (the Survey Scanner has nothing to map on Earth) | ✅ strong (the first station, shipyards) · **6I**: transportation hubs (Odyssey mooring, service from the station's tanks) |
| **Moon** | lunar regolith, ilmenite → titanium, lunar ice, anorthosite, iron, copper | low gravity; ice for water/fuel | Regolith Processor (regolith → O₂, + ilmenite); fuel from ice | solar ×1.5 | Lunar Geology, Orbital Construction, Life Support, Rover Systems samples | ✅ strong (titanium all game) · **6I**: **helium-3** — every Fusion Fuel Pellet needs raw ilmenite (a steady late-game demand) |
| **Lunar orbit** | none | stations (any orbit's machines) | as Earth orbit | solar ×1.5 | Survey Scanner maps the Moon | ⚠ generic staging orbit · **6I**: can host a hub |
| **Mars** | hematite, ferric clay, sediment, polar/subsurface ice, copper, redstone | water (extractor never runs dry) + CO₂ → fuel: the refuelling base of the inner system | Atmospheric Processor (fuel), Water Extractor, ceramic composite | solar ×0.65 (dust storms), wind (storms), fuel cells | 5 research topics, survey beacons | ✅ strong |
| **Mars orbit** | none | stations | as Earth orbit | solar ×0.9 | Survey Scanner maps Mars | ⚠ generic staging orbit · **6I**: can host a hub |
| **Mercury** | impact glass, hollows crust, gold, iron, polar ice | 4.5× sunlight: the cheapest big power | Arc Furnace runs on a few panels: 2 impact glass → Photovoltaic Wafer; iridium → conductive alloy | solar ×4.5, geothermal ×1.4 | Extreme Environments (thermal survey data) | ⚠→✅ was moderate (wafers only) · **6I**: the **Gravitational Observatory** must be built here (400 E/t for 30 min: the sunlight pays for it) and uses impact glass and wafers |
| **Venus** | sulfur, Venusian basalt, tessera, gold, redstone | dense hot air, lava | Atmospheric Collector: advanced polymer + sulfur; pressure ceramic (sulfur) | geothermal ×1.4, wind (dense, slow), solar ×0.3 | Pressure Engineering (probe telemetry) | ⚠→✅ sulfur had one recipe · **6I**: sulfur and pressure ceramic feed the Advanced Propulsion Lab; pressure ceramic the Bio-Genome Archive |
| **Asteroid belt** | iridium (Asteroid Drill), diamond, gold, asteroid ice | near-zero gravity; the only iridium | Asteroid Drill (iridium, iron) | solar ×0.14 | Asteroid Mining, Deep-Space Propulsion (iridium) | ✅ strong (iridium → alloy → superconductors, drives) · **6I**: iridium for the Comms Array and the Gravitational Observatory; asteroid ice → fusion pellets |
| **Jupiter orbit** | none (radiation belts) | stations; derelict station | — | solar ×0.04 (almost none) | Jovian Radiation (magnetosphere data) | ⚠ **weakest**: one sample, then nothing · **6I**: the **Deep-Space Communication Array** must be built here (300 E/t in nearly no sunlight: bring a Fusion Reactor or batteries) |
| **Europa** | vent minerals, ice, ocean silt, lapis, copper | the ocean: submarine bases, hydrothermal vents | Vent Generator; Cryo Condenser (frozen world) → superconductors | vent 35 E/t per vent (max 70), solar ×0.04 | Oceanography (ocean samples), wildlife | ⚠→✅ vent minerals had one recipe · **6I**: the **Bio-Genome Archive** must be built here; vent minerals are one of its samples |
| **Saturn orbit** | ring ice (2 ice crystals each) | the edge of the charted system | — | solar ×0.02 | Ring Dynamics; the Deep-Space Relay (Stage 5 capstone, once per server) | ⚠ after the relay only ice · **6I**: ring ice → Fusion Fuel Pellets (deuterium) |
| **Titan** | liquid methane, tholin sand, coal, ice | thick cold air, methane lakes | Methane Harvester (fuel), Atmospheric Collector (polymer), Cryo Condenser | wind (thick air), fuel cells on methane | Hydrocarbon Chemistry, wildlife | ✅ strong (fuel) · **6I**: the **Advanced Propulsion Lab** must be built here (16 fuel canisters burnt in its tests) |
| **Enceladus** | geyser vents, Enceladus ice, emerald | cryogenic plumes | Cryo Condenser twice as fast beside a geyser; Geyser Tap | geyser ~30 E/t per vent | Cryogenics (plume crystal) | ⚠ moderate: the fastest superconductors (which the 6I reactor and projects use: 4 per reactor, 4–8 per project) |

## Halcyon (40 ly)

| destination | main resources | permanent base advantage | specialised production | power | exploration / science | long-term use |
|---|---|---|---|---|---|---|
| **Halcyon orbit** | none | the system's stations | any orbit's machines | solar ×1.3 | Survey Scanner | ⚠ generic staging orbit · **6I**: hubs |
| **Viridia** | sunpods, threadleaf, sporewood, coal, emerald | breathable: crops outdoors | food, string/wool from threadleaf | solar ×0.95, wind | Halcyon Survey; wildlife | ✅ · **6I**: sunpods and threadleaf for the Genome Archive, sunpods for the Gene-Therapy Kit |
| **Neridia** | abyssal nodules, methane seeps, lapis, copper | the strongest tides; methane seeps (fuel) | Methane Harvester on seeps (route-planner fuel stop) | tidal up to 48 E/t | Halcyon Survey | ✅ (fuel stop; nodules in drives) |
| **Aetheris** | aether crystals, skystone, diamond | floating islands, constant wind | — | wind (strong) | Halcyon Survey | ✅ moderate (aether crystals in the Odyssey's drive, Fold Drive) · **6I**: aether crystals in the Comms Array |
| **Vulkar** | rhenium, basalt, gold, redstone | lava rivers | — | geothermal | Halcyon Survey | ✅ (rhenium: drives, Radiant Heat Shield) |

## Elysian (Stage 6E)

| destination | main resources | permanent base advantage | specialised production | power | exploration / science | long-term use |
|---|---|---|---|---|---|---|
| **Elysian orbit** | none | stations; Pathfinder relay | any orbit's machines | solar ×1.4 | relay cache | ⚠ generic staging orbit · **6I**: hubs |
| **Zephyria** | aerolith, windglass, gossamer, coal, copper | layered sky world | aerolith → structural panels, windglass → rocket engines, gossamer glider | Updraft Turbine up to 60 E/t | Zephyrian Aerology | ✅ |
| **Aurora** | vitalis, sweetglow, biolume, glowwood, emerald, lapis | breathable; crops outdoors | Vitalis Salve | solar ×0.75, wind | Aurora Biology | ✅ · **6I**: vitalis roots for the Genome Archive and the Gene-Therapy Kit |
| **Pelagia** | seagrape, brightkelp, coralstone, copper, gold | marine cultivation | Reef Tonic, coralstone pressure plating | Wave Generator ~40 E/t | Pelagic Ecology | ✅ · **6I**: seagrapes (archive), reef tonic (Gene-Therapy Kit) |

## Obsidian (Stage 6F)

| destination | main resources | permanent base advantage | specialised production | power | exploration / science | long-term use |
|---|---|---|---|---|---|---|
| **Obsidian orbit** | none | stations | any orbit's machines | solar ×1.5 | — | ⚠ generic staging orbit · **6I**: hubs |
| **Ferrus** | ferrite, lodes, the richest iron, copper, gold | Deep Drill over a lode (raw iron, copper, gold, ferrite) | ferrite plating, structural panels | solar ×0.8 | Ferrus Metallurgy | ✅ · **6I**: ferrite in the Fusion Reactor, the Gravitational Observatory and the Propulsion Lab |
| **Tempest** | fulgurite, redstone, copper | lightning | Lightning Harvester (+100,000 E a strike), Storm Cells → Storm Capacitors | lightning | Storm Electrics | ✅ · **6I**: storm cells in the Comms Array; Storm Capacitors store fusion power |
| **Infernum** | infernite, gold, diamond, redstone | magma fissures | Fissure Tap (180 E/t), thermal nozzles | fissure tap | Thermal Engineering | ✅ · **6I**: Thermal Engineering unlocks the Fusion Reactor; infernite lines it; nozzles in the Propulsion Lab and the Fuel Recycler |

## Nyx (Stage 6G)

| destination | main resources | permanent base advantage | specialised production | power | exploration / science | long-term use |
|---|---|---|---|---|---|---|
| **Nyx orbit** | none | stations; relay buoy | any orbit's machines | solar ×0.4 | buoy cache | ⚠ generic staging orbit · **6I**: hubs |
| **Noctis** | lumicap gel, photophores, gloomwood, coal, lapis | living light everywhere | Biolens, Lumicap Lanterns | wind (no sun) | Noctis Ecology | ✅ · **6I**: biolenses (Comms Array), lumicap gel and photophores (Genome Archive, Gene-Therapy Kit) |
| **Glacius** | cryo crystals, deep/glacial ice, iron, emerald | the deep cold | Deep Cryo Plant (cryogenic cores, double superconductors) | geothermal pools | Glacial Cryogeology | ✅ · **6I**: cryogenic cores cool the Fusion Reactor and the Gravitational Observatory's detectors; **Cryo Fusion Pellets** (2.5× energy) from cryo crystals; glacial/deep ice is reactor coolant |
| **Umbra** | graviton crystals, gravity wells, diamond, redstone | gravity wells (lifts) | Graviton Lattice, Gravimeter | Gravimetric Generator (≤ 45 E/t) | Umbra Gravimetry | ✅ · **6I**: graviton lattice in the Gravitational Observatory, the Propulsion Lab and the Fuel Recycler |

## Findings

**Weak long-term purpose before 6I** (one-time research sample, or a material with at most one use):
1. **Jupiter orbit** — the weakest: after Jovian Radiation, nothing. *6I*: the Comms Array is built only here.
2. **Saturn orbit** — the Deep-Space Relay is once per server; ring ice duplicates other ice. *6I*: ring ice is now
   fusion fuel (deuterium); still mostly a staging orbit (⚠ remains).
3. **Europa** — vent minerals had one recipe. *6I*: the Genome Archive is built only here and takes vent minerals.
4. **Venus** — sulfur had one recipe. *6I*: sulfur and pressure ceramic go into two projects.
5. **Mercury** — wafers only. *6I*: the Gravitational Observatory is built only here (its 400 E/t is cheap in 4.5× sun).
6. **Enceladus** — moderate (the fastest superconductors); unchanged by 6I except that the reactor and projects consume
   superconductors. ⚠ remains moderate.
7. **The staging orbits** (lunar, Mars, Halcyon, Elysian, Obsidian, Nyx) — generic by design: any orbit hosts a
   station with the orbit-only machines. *6I*: any of them can become a transportation hub where an expedition's
   Odyssey moors and is serviced. They remain ⚠ "generic" in the sense that none is unique.

**Strengthened by 6I without new production chains**: the Moon (helium-3 in every fusion pellet: a recurring
demand), the asteroid belt and Saturn's rings (ice for pellets), Titan (the Propulsion Lab burns its fuel), and every
Stage 6 world (their materials in the reactor, the projects and the reward blueprints). Nothing in 6I adds a new
intermediate component: the projects take existing materials directly.

**Not done (honest)**: no new Uranus/Neptune-class destination; Enceladus and the generic orbits keep a moderate
purpose; no unique per-orbit hub bonuses (a hub works the same in every orbit).
