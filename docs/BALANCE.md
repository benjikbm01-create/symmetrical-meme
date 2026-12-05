# Starhaven survival balance (Stage 7A; fusion pellets changed in 7G)

Legend: ✅ checked/changed · 🛠 open (a decision for a later workstream or for players). Every number below is read
from the code at `0.7.0-stage7` (class and constant named), and the journey tables are **computed by the game's own
code**: the GameTest `BalanceReport` asks `Travel.routeProblem`, `ShipStats.fuelCost` and `Travel.ticks` for every
ship class and journey and writes `build/balance-report.txt` (full tables: 14 origins × 46 places × 5 classes, plus every
Fabricator blueprint flattened into raw materials). Numbers are server defaults (`config/starhaven.properties`;
`travel.time_percent=100`); a server owner can change the O₂ capacities, generator rates and travel time.
Nothing here was *felt* by a player: the numbers are consistent or not, but whether a 28-minute crossing is exciting or
tedious needs people (see the end).

## 1. Spacecraft (`ShipClass`, `ShipStats`, `StarhavenConfig`)
| Class | Fuel | ×fuel | Range in Skylark-fuel | Slots | Cargo | Cabin O₂ | Battery | Wear/surface launch | Role |
|---|---|---|---|---|---|---|---|---|---|
| Skylark | 1,000 | 1.00 | 1,000 | 1 | 18 | 3,600 (60 min) | — | 3 | starter shuttle, Earth–Moon, narrowest hangar bays |
| Kestrel | 2,400 (3,600 with Fuel Pod) | 0.80 | 3,000 (4,500) | 3 | 27 | 7,200 | — | 3 | the long-range shuttle of the solar system |
| Condor | 3,200 (4,800) | 1.25 | 2,560 (3,840) | 3 | 18 | 14,400 | — | 4 | crew dropship: a pilot and five passengers |
| Wayfarer | 6,000 (9,000) | 1.60 | 3,750 (5,625) | 4 | — (walk-in) | 10,800 | 60,000 E | 5 | walk-in vessel; the first ship between stars |
| Odyssey | 30,000 | 3.00 | 10,000 | 8 | — (walk-in) | 86,400 | 500,000 E | 7 | crew flagship, orbit to orbit only, carries shuttles |
Every class keeps a role: the Kestrel has the most range per tank of the shuttles, the Condor carries six, the Wayfarer
is the cheapest interstellar hull and lands, the Odyssey is a home that never lands, and the Skylark needs no research,
costs 54 raw items and fits every bay. Hull: `Travel.MIN_CONDITION` 15, an overhaul costs 1 titanium per 10 % missing
(+1 circuit board below 50 %), so a Skylark flies about 28 surface launches between overhauls.

## 2. Journeys (computed; `BalanceReport`)
Fuel / tank with the **smallest upgrade set the navigation computer accepts** (Eff = Efficient Engine, DSD = Deep-Space
Drive, Rad/Therm/Heat/Press = shieldings, Pod = Fuel Pod, ISD = Interstellar Drive), time at standard engines.

| From Earth orbit to | Kestrel | Condor | Wayfarer | Odyssey |
|---|---|---|---|---|
| Moon | 280/2,400 · 1:00 | 438/3,200 · 1:00 | 560/6,000 · 1:00 | orbit only |
| Mars orbit | 2,160/2,400 · 3:00 | 2,532/3,200 · 2:15 DSD | 4,320/6,000 · 3:00 | 8,100/30,000 · 3:00 |
| Mars (surface) | 2,400/2,400 · 3:00 Heat | 2,813/3,200 · 2:15 Heat+DSD | 4,800/6,000 · 3:00 Heat | — |
| Mercury / Venus | 2,168 · Therm / 1,204 · Heat+Therm+Press | 2,540 / 1,880 | 4,335 / 2,407 | — |
| Asteroid belt | 2,086 · 5:08 | 2,445 · 3:51 DSD | 4,172 · 5:08 | — |
| Jupiter orbit / Europa | 2,300 / 2,354 · 6:00 Rad+DSD | 2,874 / 2,942 Eff+Rad+DSD | 4,599 / 4,707 Rad+DSD | 8,622/30,000 Rad+DSD |
| Saturn orbit | 2,389/2,400 · 8:37 Eff+DSD | 4,666/4,800 Pod+DSD | 5,973/6,000 DSD | 11,199/30,000 DSD |
| Titan | 3,029/3,600 Pod+Heat+DSD | 4,732/4,800 Pod+Heat+DSD | 4,846/6,000 Eff+Heat+DSD | — |
| Halcyon orbit (40 ly) | — | — | 1,536/6,000 · 20:00 ISD | 2,880/30,000 · 20:00 ISD |
| Elysian / Obsidian orbit (85 / 87 ly) | — | — | 2,239 · 28:04 / 2,267 · 28:23 ISD | |
| Nyx orbit (113 ly) | — | — | 2,578 · 31:52 ISD | 4,833/30,000 ISD |

From Earth's **surface** add the climb (Skylark-fuel 400): the Skylark reaches Earth orbit (400), the Moon (600) and
lunar orbit (550) and nothing else. Way home to Earth orbit (no upgrades): Mars 2,320 (Kestrel) / 4,640 (Wayfarer),
Saturn orbit 2,389 / 5,973, Titan 3,143 (Kestrel with a Pod) / 8,380 (Wayfarer with a Pod).
- ✅ **Everything is connected.** Breadth-first over legs some class can fly: every one of the 46 places is reachable
  from Earth and Earth from every place (`BalanceReport` asserts it).
- ✅ **Direct legs no class can fly** (staging needed): only Saturn orbit → Venus and Titan → Venus. Stage through
  Earth or Mars orbit. Intended: the outer planets are reached by staging, not impossible.
- **Tight on purpose**: the Kestrel lands on Mars from Earth orbit with exactly a full tank (2,400/2,400); staging via
  Mars orbit is cheaper (2,160 + 200) and leaves room for the 5-fuel "bring it onto the pad" hop. Saturn orbit from
  Earth orbit is 2,389/2,400 with Efficient Engine + DSD. Travel needs planning; nothing is impossible.
- Durations at 100 %: surface↔orbit 20 s, Earth↔Moon 60 s, other moons 45 s, Earth→Mars 3 min, →Jupiter 6–8 min,
  →Saturn 8.6–11.5 min, Halcyon 20 min, Elysian/Obsidian 28 min, Nyx 32 min (Ion Drive ×0.55 in-system, ×0.8 between
  stars; Fold Drive Mk II ×0.65 between stars; Fusion Drive cruise ×0.35 between planets).

## 3. Fuel production (`FuelRefineryBlockEntity`, `AtmosphericProcessorBlockEntity`, `MethaneHarvesterBlockEntity`)
| Source | Feed | Output | Time | Power | Energy per fuel |
|---|---|---|---|---|---|
| Fuel Refinery (anywhere) | 1 coal, charcoal or ice crystal | 50 fuel | 4 s | 20 E/t (1,600 E) | 32 E |
| Atmospheric Processor (Mars, open sky) | 4 water (CO₂ from the air) | 1 canister = 100 fuel | 10 s | 40 E/t (8,000 E) | 80 E (+ water: 1,200 E/unit from a Water Extractor) |
| Methane Harvester (Titan, Neridia seeps) | the lake (never runs out) | 100 fuel | 12 s | 15 E/t (3,600 E) | 36 E |
| Fuel Cell Generator (back to power) | 1 canister | 6,000 E | 10 s at 30 E/t | — | 60 E out per fuel |
| Odyssey reactor | ship fuel | 2 fuel/s → 400 E/s | — | — | 200 E per fuel |
A Skylark tank is 20 coal; a Kestrel trip to Saturn ≈ 48 coal. Fuel is cheap to *make* on Earth; what travel plans
around is the **tank** (range per leg), the modules and the fuel for the way back, which has to be carried (canisters in
cargo) or made at the destination (ice on the Moon and Mars, methane on Titan and Neridia).

## 4. Oxygen (`StarhavenConfig`, `HabitatManager`, `Oxygen`)
| Item | Value |
|---|---|
| Breathing | 1 O₂/s per person (suit, habitat, craft, vessel); ×2 in heat/cold without Thermal Lining; ×1.5 in a Mars dust storm |
| Suit | 300 (5 min) · Oxygen Reserve 600 · Advanced Life Support 1,200 |
| Tanks | Oxygen Tank 300 (5 raw items) · High-Capacity 600 · Oxygen Candle 90 once |
| Warnings | at **60 s and 20 s of air at the current rate** (Stage 7A; was 60 and 20 O₂ — see §9) |
| Oxygen Generator | 20 O₂/s for 12 E/t (12 E per O₂); 1 water = 240 O₂; no water on a breathable world (compresses air) |
| Regolith Processor | 60 O₂ per 10 s for 40 E/t + regolith (133 E per O₂, no water) |
| Storage | tank 4,000 · large 16,000 · generator buffer 1,000 |
| Flows | distributor 40 O₂/s (4 E/t) · refill station / craft → suit 30 O₂/s · dock/pad → craft 60 O₂/s · Odyssey tap 200/s |
| Habitats | Room 2,000 · Large 4,500 · corridor 600 · airlock 400; breathable from 30 % |
| Craft | rover 1,800 · exosuit 1,200 · Selkie 2,400 · Skylark 3,600 · Kestrel 7,200 · Wayfarer 10,800 · Condor 14,400 · Odyssey 86,400 |
One generator keeps 20 people breathing; one Water Canister (8 water) is 32 person-minutes.

## 5. Power (`SolarPanelBlockEntity`, `EnvironmentGenerator`, `BatteryBlockEntity`, Stage 6 machines)
| Producer | Output |
|---|---|
| Solar Panel | 10 E/t × sunlight (Moon 15, Mercury 45, Mars 6.5 and less in storms, Jupiter 0.4, Saturn 0.2; orbits always lit); Advanced ×2 |
| Wind Turbine | 14 × air density × height (0.6–2) × gust (0.3–1.0) × storm; Earth ≈ 11 E/t on average, Titan ×1.5, Aetheris ×2.2 |
| Vent / Geothermal / Geyser / Tidal / Updraft / Wave | 35 per vent (max 70) / 25 per lava (×3, ×1.4 hot) / ≈30 per vent / up to 48 / up to 60 by day / ≈40 |
| Fuel Cell | 30 E/t per canister (6,000 E) |
| Gravimetric (Umbra) / Fissure Tap (Infernum) / Lightning Harvester (Tempest) | 45 E/t / 90 per fissure (max 2) / 100,000 E per strike, released 2,000 E/t |
| Fusion Reactor | up to 800 E/t, follows the load; pellet 4,000,000 E (cryo 10,000,000) |
| Batteries | Battery 40,000 · Battery Bank 120,000 (3 Batteries' cells in one block) · Storm Capacitor 400,000 · Lightning Harvester 300,000 |

| Consumer | Draw |
|---|---|
| Distributor 4 · Oxygen Generator 12 · Research Station 15 · Methane Harvester 15 · Refinery 20 · Water Extractor 20 · Crystallizer 30 · Asteroid Drill 30 · Collector 30 · Processor 40 · Regolith 40 · Survey Scanner 60 · Cryo Condenser 80 · Observatory 120 · Deep Drill 120 · Deep Cryo 120 · Nebula Collector 140 · Relay 150 · Arc Furnace 160 · Nav Array 200 · Horizon Array 200 | E/t |
| Capstones and projects | relay 10 min × 150 E/t (1.8 M E), route 20 min × 200 E/t (4.8 M E), observatory surveys 15–20 min × 120 E/t, science projects 20–30 min × 200–400 E/t |
| Odyssey life support | 60 E/s + 20 E/s per person; electrolysis 40 E per O₂, up to 20 O₂/s |

## 6. Vehicles (`RoverEntity`, `ExosuitEntity`, `SubmersibleEntity`)
Rover 24,000 E (delivered half charged from a new kit), Exosuit 30,000 E (about 20 min of walking; drill 10 E per block,
25 with the Drill Arm; jump jets 6 E per tick), Selkie 40,000 E; charging pad 60 E/t; Portable Power Cell 8,000 E once.

## 7. Crafting costs (raw items, flattened through blueprints; `BalanceReport`)
Suit 27 (helmet 7, torso 9, legs 7, boots 4), Oxygen Tank 5, High-Capacity Tank 10, suit modules 6–20; first machines
9–13 (solar 9, generator 10, battery 11, refinery 13); Skylark kit 54; Battery Bank 36; Pathfinder Rover 57, Strider 59,
Selkie 50; ship modules 6–59 (Heat Shield 10, Fuel Pod 14, Efficient Engine 21, DSD 38, Ion 51, Fusion 59);
Interstellar Drive 138, Fold Drive Mk II 228, Deep-Space Relay 114, Observatory 106, Nav Array 82; Odyssey yard stages
≈ 510 in all (12 + 4 trusses, 16 hull platings, 2 reactor cores, 4 life-support modules, 2 drive assemblies, 2 hangar
systems). Kestrel / Condor / Wayfarer at a Shipyard: 16 / 28 / 40 titanium plus engines, tanks, cockpit, gear.
The expensive items are the late, optional ones that replace a whole tier (the drives between stars); nothing on the
path to the Moon, Mars or the first base costs more than a Skylark.

## 8. Hazards (`SurvivalTicker`, `Hazards`, Stage 6 worlds)
| Hazard | Damage | Warning / counter |
|---|---|---|
| Vacuum without the full suit | 3 / s | message at once; the suit |
| Out of oxygen | 2 / s | warnings at 60 s and 20 s of air; candle, tanks, any craft |
| Venus pressure / acid | 2 / 1 per s | Pressure Layer module |
| Radiation | sickness at 300 dose (orbit +1/s, Jovian +2/s, Mars ½/s) | PDA dose, Radiation Shielding ×¼, fades 3/s under shelter |
| Tempest lightning | 6 (3 hearts) | 45 s storm warning, 2.5 s of static before a strike; any roof, a vehicle or a lightning rod |
| Infernum radiant heat | 2 / s within 4 blocks of lava or a fissure | hint + message; the Radiant Heat Shield (made from Halcyon rhenium before you go) |
| Glacius deep cold | freezing, then 1 per period | message; Thermal Lining, light, a habitat |
| Umbra tidal zone | 2 every 2 s after 3 s | warning band at 260, zone at 320 |
| Deep-space arcs / reactor leaks / breaches | 3 / dose 4 (1 shielded) / pull | 30-tick sparks; warning radius 11; hold on, seal with a panel |
Every lethal hazard announces itself and has a counter the player can build before meeting it. ✅

## 9. Outliers and changes
| | Finding (numbers) | Decision |
|---|---|---|
| ✅ changed | **Oxygen warnings came late wherever breathing is faster.** The "low" warning fired at 60 O₂ and "critical" at 20 O₂, but in heat/cold without Thermal Lining (2/s) that is 30 s and 10 s, in a cold Mars storm (2.5/s) 24 s and 8 s; and stepping into a cold crater with 100 O₂ never warned until the critical crossing. | Thresholds are now 60 s and 20 s of air **at the current rate** (`SurvivalTicker`, DECISIONS 74); a rate rise warns at once; the message shows the real time left. Nothing saved changes. |
| ✅ changed | Audio: exosuit jump jets stacked 5 copies (+7 dB, louder than music); rover drive ~3.5 dB under the music for a whole drive; drills audible for hours at a base. | Lowered (AUDIO.md, "Stage 7A — mix review"; DECISIONS 73). |
| kept (7G) | **A crossing between stars costs less fuel than a trip to Mars or Saturn.** Wayfarer from Earth orbit: Halcyon 1,536, Nyx 2,578 vs. Mars orbit 4,320, Saturn orbit 5,973. The Interstellar Drive's ×0.4 (Stage 5) makes the fold field do the work. | Kept (DECISIONS 81): fuel is cheap to make (§3), so the gates between stars are the drive (138 raw items), the charted route (capstone or a 15–20 min survey) and 20–32 minutes, not fuel. Changing it would move Stage 5/6 constants that `PropulsionGameTests.existingEnginesKeepTheirEffects` pins and the handbook quotes. Revisit with players. |
| ✅ changed (7G) | **Fusion pellets made late-game energy (and fuel made from it) almost free.** Before: 2 pellets (8,000,000 E) from 3 ice crystals + 1 raw ilmenite — 2 raw items per pellet; one pellet equalled 667 fuel-cell canisters, or through an Atmospheric Processor on Mars at 8,000 E per canister 500 canisters (50,000 fuel). | Every pellet blueprint (ilmenite or helium-3; standard or cryo) now makes **1** pellet and needs **1 Superconductor** (Arc Furnace + Cryo Condenser on a frozen world): ≈ 4⅔ raw items per pellet incl. ⅔ iridium ingot (2.3× before) plus ~96,000 E of processing and a cold-world step. Pellet energy, reactor and tests unchanged (DECISIONS 80). A pellet still makes ~500 canisters: accepted, because fuel is cheap by design (1 ice = 50 fuel at a Refinery) and travel is gated by tanks, modules, drives, routes and time. |
| 🛠 open | The HUD's O₂ readout counts units as seconds (`Oxygen.time`), so in heat or cold the "4:05" shown lasts half as long. The warning message is now right; the HUD is the GUI workstream's. | GUI redesign: show time at the current rate (FLAG_COLD/FLAG_STORM are already synced). |
| kept | The Battery Bank holds exactly three Batteries' charge (120,000 = 3 × 40,000) and costs three Batteries plus casing: it buys density (one block in a hull or a ship), not capacity. | Kept; documented. |
| kept | The Skylark reaches only the Earth–Moon system (1,000 fuel, one slot) and the Kestrel outranges it everywhere. | Kept: the Skylark needs no research, costs 54 raw items, fits the narrowest Odyssey bays and is the cheap Earth–Moon ferry. |
| kept | Two legs need staging (Saturn orbit / Titan → Venus). | Kept: staging through an inner orbit is the intended way. |

## 10. What only players can answer (🛠)
Whether 5 minutes of suit air is tense or punishing; whether 20–32-minute crossings are an event or a wait (the
Wayfarer and the Odyssey can be walked during them); the fusion and fold-drive economy; the Odyssey's cost and 20-minute
build; capstone and project lengths; the mix (nobody can listen in this sandbox).

## 11. Automation (Stage 7G, `docs/STAGE7_AUTOMATION.md`)
| Machine | Rate | Power | Notes |
|---|---|---|---|
| Crop Harvester | checks one column of its 9 × 9 field per tick (a sweep ≈ 4 s), picks a plant at most every 4 ticks | 2 E/t + 60 E per plant | never speeds growth: output = what the field grows while loaded |
| Excavator | 4 + 4 × hardness ticks per block (stone 10 = 2 blocks/s; ores and deepslate 16) | 40 E/t (stone 400 E/block) | finite ground; 9 × 9 pit is 81 blocks per layer |
| Transfer Node | 4 items / 8 ticks (≤ 10/s) | 8 E per batch that moved (2 E per item) | a hopper moves 2.5/s for nothing |
| Sorting Hub | 16 items / 4 ticks (≤ 80/s) | 4 E per batch | |
| Storage Vault | 108 slots | Sort 200 E; storing/taking free | |
| Induction Furnace | half the recipe time (ore 100 ticks = 12/min) | 30 E/t = 3,000 E per ore | a furnace uses 1/8 coal per item; coal = 50 fuel = 1,600 E at the Refinery |
| Auto-Fabricator | 160 ticks per run (7.5 runs/min) | 40 E/t = 6,400 E per run | the hand Fabricator is instant: the machine buys unattended repetition, not speed |
Measured on a dedicated server (TESTING.md, Stage 7G): items per minute and energy per machine.

