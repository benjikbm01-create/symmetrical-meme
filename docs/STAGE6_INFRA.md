# Stage 6I — Infrastructure: fusion power, transportation hubs, science projects

Workstream **Infrastructure** (checkpoint 6I) of Stage 6 (`0.6.0-stage6`), brief §85–93. Advanced projects that reward
a network of bases and keep earlier worlds useful. Legend: ✅ implemented and covered by a test that ran for real,
🛠 planned / not done. Decisions 63–66 in `DECISIONS.md`; the destination audit is `PLANETARY_PURPOSES.md`.

| | |
|---|---|
| Package | `com.starhaven.infra` (common), `com.starhaven.client.infra.InfraScreen` (client) |
| Generators | `tools/data/generate_stage6_infra_data.py` (text, advancements, handbook, tags, loot), `tools/art/generate_textures_stage6_infra.py` (textures, models, blockstates, `docs/art/contact_sheet_stage6_infra.png`) |
| Checks | GameTests `InfraGameTests` (10); `./gradlew runInfraCheck` (dedicated server, fresh world in `build/infracheck`, port 25750); `./gradlew runInfraShots` (real client, `build/infrashots`, marker `infra-shots`) |
| Screenshots | `docs/screenshots/stage6_infra/` |

## 1. Fusion Reactor ✅ (`fusion_reactor`, `FusionReactor`)
The power plant of big habitats, stations and shipyards.

| rule | value |
|---|---|
| output | up to **800 E/t**, following the load: last tick's use + the room left in the grid's batteries − the other generators − this tick's output still in the pool. Full batteries and nothing running → standby, nothing burnt |
| fuel | **Fusion Fuel Pellet** `fusion_fuel_pellet` 4,000,000 E (≈ 4 min 10 s at full output); **Cryo Fusion Pellet** `cryo_fusion_pellet` 10,000,000 E. A one-stack fuel bay: Load/Take out on the panel, or a hopper (it never gives pellets back to a hopper) |
| cooling | at least **2 of 6 faces** against water (any) or a block in `starhaven:fusion_coolant` (vanilla ice, packed/blue ice, snow block, powder snow, lunar/polar/subsurface/asteroid/ring/Europa/chaos/Enceladus/tiger-stripe/Titan ice, glacial and deep ice, rime snow and crystals). Checked once a second |
| safety | without coolant or fuel, or switched off, it shuts down and says why; no explosion, no wear, no random failure |
| storage | none: Battery Banks, Batteries and Storm Capacitors on the grid |
| status | the panel: state, output bar, coolant faces, the bay, energy left, **how long it lasts at the current and at full output (h/min)**, energy made so far and pellets used, the grid line; refreshed once a second |
| unloaded | pauses (block entity ticks only while loaded; no catch-up — checked for real on a dedicated server) |
| saved | `Items`, `Charge`, `On`, `Produced`, `PelletsUsed`, `StarhavenDataVersion` 4 |

Blueprints (Fabricator): **Fusion Reactor** (Electronics, research Thermal Engineering/Infernum): 6 ferrite ingot
(Ferrus), 2 cryogenic core (Glacius), 4 superconductor, 2 infernite ingot (Infernum), 4 circuit board.
**Fusion Fuel Pellet** ×2 (Thermal Engineering): 3 ice crystal (deuterium: Moon, Mars, belt, Saturn's rings) + 1 raw
ilmenite (helium-3: the Moon). **Cryo Fusion Pellet** ×2 (Glacial Cryogeology): 2 cryo crystal + 1 raw ilmenite.

## 2. Orbital transportation hubs ✅ (`hub_console`, `HubConsole`, `Hubs`, `InfraData`)
A Hub Console on a player-built orbital station (within 96 blocks of its centre) registers the station as a hub (one
per station; a second console says so). Register: `starhaven_infra` (SavedData, `StarhavenDataVersion` 4).

| feature | how |
|---|---|
| **Flagship mooring** | 40 blocks out from the console's front, the ship lying alongside (yaw = facing rotated clockwise). Clear = no blocks within 8 of the hull, no other Odyssey (the ship's own parking rule) |
| **Arrival** | `Odysseys.arrive`: an Odyssey arriving in an orbit with a usable hub (its owner's crew's hubs first, then open hubs) whose mooring is clear moors there ("Mooring at …", hint `hub_mooring`); otherwise its own lane as before |
| **Mooring hop** | from the console: an Odyssey parked elsewhere in the same orbit, owner/captain/pilot, 25 fuel, mooring clear (`Hubs.moor`, `Odysseys.relocate`: the record moves, a new shell; people and shuttles aboard stay aboard) |
| **Service** | switched on by the moored ship's crew: up to **50 fuel/s** from Fuel Storage Tanks within 8 blocks, **300 O₂/s** from Oxygen Storage Tanks within 8 blocks, **100 E/t** from the station's power grid, never more than the ship has room for; moved, never made; only while the station is loaded |
| **Facilities** | mooring clear, fuel depot (≥ 1 fuel tank), air store (≥ 1 oxygen tank), cargo preparation (≥ 54 slots of chests/barrels/lockers within 12), meeting area (≥ 4 seats: `starhaven:hub_seats` = chair, Odyssey sofa, captain's chair), a shuttle dock on the station. All → a **recognised hub** (advancement `transport_hub`) |
| **Navigation** | the Odyssey bridge lists "Hub X: moors here, fuel, air (as last seen)" under each destination and in the departure check; the galaxy route planner lists hubs with fuel as refuelling stops (`RoutePlan.refuel`) |
| **Access** | open to every Odyssey by default; the hub's owner can make it crew-only and rename it |
| **Board** | a Board button takes a permitted player into the moored ship's boarding hall (`Odysseys.board`) |

Blueprint: **Hub Console** (Spacecraft, Deep-Space Propulsion): 6 titanium, 4 circuit board, 2 conductive alloy, 2 glass panes.

## 3. Long-term science projects ✅ (`project_console`, `ProjectConsole`, `Projects`)
One Project Console holds one project. Anyone starts one where it belongs; anyone may deliver (items leave the
inventory the moment they are counted, only what is still needed, never twice; abandoning before the run or breaking
the console drops every delivered item). After the third stage: a powered run that advances only while the console is
loaded and powered (`capstone.time_percent` scales it). On completion everyone within 32 blocks and the starter learn
the reward (a `research_` id, crew-shared); anyone who later comes within 12 blocks learns it too.

| project | where | stages (materials) | run | reward (research id) |
|---|---|---|---|---|
| **Deep-Space Communication Array** `comms_array` | Jupiter orbit | dish: 8 iridium, 16 titanium, 8 structural panel · receivers: 4 superconductor, 2 biolens (Noctis), 4 photonic crystal · signal core: 2 storm cell (Tempest), 8 circuit board, 4 aether crystal (Aetheris) | 30 min, 300 E/t | Deep-Space Observatory surveys twice as fast near a knower (`research_project_comms_array`) |
| **Gravitational Observatory** `gravity_observatory` | Mercury | foundation: 16 impact glass (Mercury), 8 ferrite · arms: 4 graviton lattice (Umbra), 4 superconductor, 4 iridium · detectors: 2 cryogenic core (Glacius), 4 photovoltaic wafer, 4 circuit board | 30 min, 400 E/t | Orbital Survey Scanners twice as fast, 40 finds instead of 24 (`research_project_gravity_observatory`) |
| **Bio-Genome Archive** `genome_archive` | Europa | vault: 4 pressure ceramic (Venus), 4 habitat insulation, 8 titanium · samples (Sol, Halcyon): 16 wheat, 4 vent minerals (Europa), 8 sunpod, 8 threadleaf fibre (Viridia) · samples (Elysian, Nyx): 8 vitalis root (Aurora), 8 seagrape (Pelagia), 8 lumicap gel, 4 photophore extract (Noctis) | 20 min, 200 E/t | blueprint **Gene-Therapy Kit** (`research_project_genome_archive`) |
| **Advanced Propulsion Lab** `propulsion_lab` | Titan | test stand: 8 ferrite, 8 infernite · injectors: 4 thermal nozzle, 8 sulfur (Venus), 4 pressure ceramic · field coils: 2 graviton lattice, 4 superconductor, 16 fuel canister | 30 min, 300 E/t | blueprint **Fuel Recycler** (`research_project_propulsion_lab`) |

Reward items: **Gene-Therapy Kit** `gene_therapy_kit` (Survival; 2 vitalis root, 1 reef tonic, 2 lumicap gel, 1 sunpod):
heals 8 hearts, Regeneration II 20 s, Resistance 60 s, clears every harmful effect and the radiation dose (advancement
`gene_therapy`). **Fuel Recycler** `upgrade_fuel_recycler` (Spacecraft; 1 graviton lattice, 1 thermal nozzle,
2 infernite, 2 superconductor, 2 circuit board): `Upgrade.FUEL_RECYCLER` (appended), any craft, every journey ×0.85 fuel
(`Propulsion.legFuelFactor`).

Blueprint: **Project Console** (Electronics, Deep-Space Propulsion): 4 titanium, 4 circuit board, 2 superconductor, 2 glass panes.

## 4. Flagship customisation (light) ✅
The Odyssey's owner renames the ship on the People page (text box + "Rename ship"); the shell, panels and bays follow
the record. Skipped on purpose (DECISIONS 66): name-plate block, berth colour variants, hangar lighting variants.

## 5. Planetary purposes ✅
`docs/PLANETARY_PURPOSES.md`: every destination with resources, base advantages, production, power, science and
long-term use, from the code. Weak before 6I: Jupiter orbit (weakest), Saturn orbit, Europa, Venus, Mercury, Enceladus,
the generic staging orbits. 6I ties the Comms Array to Jupiter orbit, the observatory to Mercury, the archive to Europa,
the lab to Titan; sulfur/pressure ceramic (Venus), vent minerals (Europa), impact glass/wafers (Mercury) and ice/ilmenite
(fusion fuel: Moon, belt, Saturn's rings) gain recurring uses. Still moderate: Enceladus, Saturn orbit, the staging orbits.

## Ids (permanent; never rename)
| kind | ids |
|---|---|
| blocks + block items | `fusion_reactor`, `hub_console`, `project_console` (facing, lit; pickaxe; power conductors; drop themselves) |
| block entities | `fusion_reactor`, `hub_console`, `project_console` |
| items | `fusion_fuel_pellet`, `cryo_fusion_pellet`, `gene_therapy_kit`, `upgrade_fuel_recycler` |
| block tags | `starhaven:fusion_coolant`, `starhaven:hub_seats` |
| SavedData | `starhaven_infra` (hubs) |
| research (rewards) | `research_project_comms_array`, `research_project_gravity_observatory`, `research_project_genome_archive`, `research_project_propulsion_lab` |
| Fabricator | `fusion_reactor`, `fusion_fuel_pellet`, `cryo_fusion_pellet`, `hub_console`, `project_console`, `gene_therapy_kit`, `upgrade_fuel_recycler` |
| advancements | `fusion_power` (parent `obsidian_arrival`), `transport_hub` (`odyssey_commissioned`), `project_comms_array` (`jupiter`), `project_gravity_observatory` (`mercury`), `project_genome_archive` (`europa`), `project_propulsion_lab` (`titan`), `gene_therapy` |
| hints | `fusion_reactor`, `transport_hub`, `hub_mooring`, `science_project` |
| PDA handbook | `fusion_power`, `transport_hubs`, `science_projects` |
| panel kind | `infra` (pages `fusion`, `hub`, `project`), client `InfraScreen` |
| upgrade | `Upgrade.FUEL_RECYCLER` (appended) |

Data versions: no bump — every store is new (`starhaven_infra`, the three block entities) and carries version 4.

## Tests
See `TESTING.md` § "Stage 6I infrastructure" for the numbers.

## Merge notes (shared files touched; each change is small and marked "Stage 6I")
`Starhaven` (init line), `space/Panels` (kind `infra`), `client/StarhavenClient` (screen), `client/odyssey/OdysseyScreen`
(protected constructor with a kind), `odyssey/OdysseyPanels` (`Page` public; hub notes on the bridge; owner rename),
`odyssey/Odysseys` (arrival prefers a hub's mooring; `relocate`), `propulsion/RoutePlan` (hubs as refuelling stops),
`propulsion/Propulsion` (Fuel Recycler factor), `space/Upgrade` (`FUEL_RECYCLER` appended), `galaxy/DeepSpaceObservatory`
and `industry/SurveyScanner` (project rewards), `fabricator/FabricatorRecipes` (recipes), `guide/Hints` (4 ids),
`build.gradle` (`infraCheck`, `infraShots`), the gametest `fabric.mod.json`. Generated, merged idempotently: `en_us.json`,
`handbook.json`, `tools/data/handbook_en.json`, `power_conductors.json`, `mineable/pickaxe.json`.
