# Stage 6 content contract — The Deep Space Update (the Odyssey: systems and art)

Exact identifiers (namespace `starhaven`) added in Stage 6 (0.6.0-stage6) by workstreams O-sys (systems) and O-art
(interior, decor, exterior), merged. Same rules as the earlier contracts: these ids are permanent (never renamed or
removed; retired things stay registered). ✅ = registered and covered by a test (GameTests `Stage6OdysseyGameTests`,
`OdysseyGameTests` and/or the phase 8/8b self-test on the real interior), 🛠 = planned.

## Ship class
| id | what | notes |
|---|---|---|
| `ShipClass.ODYSSEY` (saved id `odyssey`, appended) | ✅ the expedition flagship | 30,000 fuel, 500,000 E battery, 86,400 O₂ air (`oxygen.ship.odyssey`), 1,024 water, 8 upgrade slots, fuel factor 3.0 (Wayfarer 1.6), never lands, interstellar-capable with the Interstellar Drive |

## Entity
| id | what |
|---|---|
| `odyssey` | ✅ the Odyssey's exterior shell (`OdysseyEntity`): mirrors the `VesselRecord`, stale copies remove themselves, 24 × 14 click box, not pushable, no collision; client tracking range 64 chunks (capped by the view distance), drawn by `OdysseyRenderer` up to 1,024 blocks |

## Blocks
| id | kind | notes |
|---|---|---|
| `flagship_yard` | ✅ machine (facing, lit), item, drops itself | orbital construction console: order, co-operative deliveries, build period while someone is within 64 blocks |
| `odyssey_reactor` | ✅ system block (facing, unbreakable in survival, no item) | reactor panel: 2 fuel/s → 400 E/s (200 E per fuel) |
| `life_support_core` | ✅ system block | life-support panel: air hours at the current occupancy, water, electrolyser |
| `nav_table` | ✅ system block | the bridge: destinations, departure check, journey |
| `comms_console` | ✅ system block | people: roles, invitations, boarding, berths |
| `medical_station` | ✅ system block | heals up to 10 health at 250 E per point from the ship's battery |
| `berth_plaque` | ✅ system block | claim / show / give up a berth (with its locker) |
| `ship_power_tap` | ✅ system machine (facing, lit) + block entity | the ship's battery on the interior power grid, 400 E/t each way |
| `ship_oxygen_tap` | ✅ system machine (facing, lit) + block entity | the ship's air on the interior oxygen network, 200 O₂/s each way; sneak-click: also fill the network's tanks |

Reused at the anchors (existing ids). Placed by the fit-out (`OdysseyFitout`): `helm_console`, `engineering_console`,
`research_station` (lab), `docking_port` (3 hangar bays, registered with `Dock.vessel`), with the system blocks above
(4 power taps, 3 oxygen taps, 12 berth plaques). Placed by the interior build itself: `vessel_hatch` (2 airlocks),
`status_display` (25), `vehicle_charging_pad` (3), `bunk` and `locker` (one of each per berth), `deck_map_terminal` (11).

## Decor blocks (workstream O-art, `odyssey.OdysseyDecor`) ✅
Protected structure (unbreakable in survival, no drops, no item, not in the Fabricator):
| id | states | notes |
|---|---|---|
| `odyssey_hull` | `style` = panel, trim, rib, dark, vent, ceiling, window_frame, light | walls, roof; `light` gives light 15 |
| `odyssey_deck` | `style` = plating, tile, carpet, grate, hazard, guide, pad, light, light_tile, light_carpet | the floors between and under the decks; in `power_conductors` and `oxygen_conductors` (each deck is one grid) |
| `odyssey_viewport` | — | frameless window glass (translucent) |
| `odyssey_hangar_field` | — | the membrane over the hangar: craft, items and mobs pass, a player on foot meets a solid top |

Fabricator (category Habitat, no research), each with its item and loot table (drops itself):
`odyssey_wall_panel`, `odyssey_wall_panel_dark`, `odyssey_wainscot`, `odyssey_floor_tile`, `odyssey_floor_grate`,
`odyssey_carpet`, `odyssey_vent`, `odyssey_frame`, `odyssey_ceiling_light`, `odyssey_light_strip` (wall-mounted),
`odyssey_tank`, `odyssey_beam` (axis), `odyssey_conduit` (axis; carries power and oxygen), `odyssey_counter`,
`odyssey_console`, `odyssey_sofa` (sit), `odyssey_captain_chair` (sit), `odyssey_railing` (1.5-high collision),
`odyssey_sign` (`room` = bridge, navigation, comms, lab, medical, quarters, galley, observation, engineering, reactor,
life_support, fuel, cargo, workshop, hydroponics, hangar, airlock, elevator; sneak-right-click cycles),
`odyssey_arrow_sign` (`arrow` = up, right, down, left), `deck_map_terminal` (opens the deck map, client only).
All are in `minecraft:mineable/pickaxe`.

## Interior and exterior data (O-art) ✅
| what | where |
|---|---|
| Interior design (palette + run-length z-slices, 63 × 19 × 120, 151 block states) | `data/starhaven/odyssey/interior.gz` |
| Layout API (anchors, 28 room entries / 26 room ids, 12 berths, 3 bays, 4 lifts) | `odyssey.OdysseyLayout` (generated) |
| Deck-map plan textures | `textures/gui/odyssey_deck_0.png`, `odyssey_deck_1.png` |
| Exterior model and atlas (219 boxes, 972 faces, 2048 × 1024 + lights / strobe / thrust layers) | `client.odyssey.OdysseyGeometry` (generated), `textures/entity/odyssey{,_lights,_strobe,_thrust}.png` |
| Room names (deck map, signs) | `odyssey.starhaven.room.<id>`, `odyssey.starhaven.sign.<pictogram>` |

## Block entities
`flagship_yard`, `ship_power_tap`, `ship_oxygen_tap` ✅

## Items
| id | recipe (Fabricator, research `research_deep_space_propulsion`) |
|---|---|
| `flagship_yard` | ✅ 16 titanium ingot, 8 circuit board, 8 structural panel, 1 docking port |
| `structural_truss` (×2) | ✅ 4 titanium ingot, 4 iron ingot, 2 structural panel |
| `flagship_hull_plating` (×2) | ✅ 3 titanium ingot, 2 ceramic composite, 1 advanced polymer |
| `reactor_core` | ✅ 4 energy cell, 2 superconductor, 4 iridium ingot, 4 circuit board |
| `life_support_module` | ✅ 1 oxygen generator, 1 oxygen storage tank, 2 advanced polymer, 2 circuit board |
| `flagship_drive_assembly` | ✅ 2 rocket engine, 4 superconductor, 4 rhenium ingot, 2 aether crystal |
| `hangar_systems` | ✅ 1 docking port, 4 conductive alloy, 4 titanium ingot, 3 circuit board |

Creative tab: `starhaven:odyssey`.

## Yard stages (`FlagshipYard.STAGES`)
keel 12 truss · hull 16 plating + 4 truss · reactor 2 cores · life_support 3 modules · drive 2 drive assemblies ·
fitout 2 hangar systems + 1 module; then `odyssey.build_seconds` (default 1,200 s) while someone is near.

## Saved data (no version bump: every field is new and defaults safely when absent)
`VesselRecord` NBT (written for Odysseys only): `Roles`, `Names`, `Berths`, `Lockers`, `PublicBoarding`, `Journey`,
`Participants`, `BayService`, `Away`, `ReactorOn`. `Dock` NBT: `Vessel`, `Bay` (absent = ordinary dock).
`flagship_yard` BE: `Stage`, `Delivered`, `Orderer`, `OrdererName`, `ShipName`, `LastBuilt`, `Progress`, `Contributors`.
`ship_oxygen_tap` BE: `FillTanks`. All carry `StarhavenDataVersion` 4 (unchanged).

## Config
`oxygen.ship.odyssey` (86,400), `odyssey.build_seconds` (1,200). ✅

## Advancements
`odyssey_yard`, `odyssey_commissioned`, `odyssey_first_voyage`, `odyssey_shuttle_docked`, `odyssey_expedition` ✅

## Hints
`odyssey_yard`, `odyssey_aboard`, `odyssey_life_support`, `odyssey_bridge`, `odyssey_journey`, `odyssey_bays`, `odyssey_berth` ✅

## PDA handbook chapters
`odyssey`, `odyssey_construction`, `odyssey_layout`, `odyssey_life_support`, `odyssey_power`, `odyssey_navigation`,
`odyssey_roles`, `odyssey_docking`, `odyssey_expeditions`, `odyssey_cargo`, `odyssey_engines`, `odyssey_emergencies`,
`odyssey_customising` ✅ (text present; screen rendering not screenshot-tested)

## Panels
Panel kind `odyssey` (pages `bridge`, `roles`, `reactor`, `life`, `yard`) — one generic server-driven screen
(`client.odyssey.OdysseyScreen`). The Docking Port screen shows a bay's ship reserves and the service switch.

## Stage 6D propulsion (workstream Propulsion) ✅
Details: `STAGE6_PROPULSION.md`. Never rename these ids.

| id | kind | notes |
|---|---|---|
| `starhaven:upgrade_fusion_drive` | item (`UpgradeItem`), `Upgrade.FUSION_DRIVE` (appended) | Wayfarer, Condor, Odyssey; Fabricator `upgrade_fusion_drive` (Halcyon Survey) |
| `starhaven:upgrade_fold_drive` | item (`UpgradeItem`), `Upgrade.FOLD_DRIVE` (appended) | "Fold Drive Mk II", vessels; Fabricator `upgrade_fold_drive` (Zephyrian Aerology) |
| `starhaven:first_fusion_journey` | advancement "Star in a Bottle" (parent `interstellar_route`) | awarded on departure on a lit fusion torch |
| `route_plan`, `fusion_journey`, `fold_journey` | hints | |
| `propulsion` | PDA handbook chapter (after `galaxy`) | engines compared |
| `starhaven:route_plan_request` / `starhaven:route_plan_info` | network payloads (`PlanNet`) | the planner's round trip |
| `engines` | Odyssey panel page (`OdysseyPanels.ENGINES`); `galaxy` a client-handled bridge button | |

Saved data: none (plans are per player while the server runs). No data version change.

## Stage 6I infrastructure (workstream Infrastructure) ✅
Details: `STAGE6_INFRA.md`. Never rename these ids.

| id | kind | notes |
|---|---|---|
| `fusion_reactor` | machine block (facing, lit) + item + block entity | up to 800 E/t following the load; pellets; 2+ faces of water/ice; Fabricator (Thermal Engineering) |
| `hub_console` | machine block + item + block entity | makes a station a transportation hub; Odyssey mooring 40 blocks out; service from the station's tanks/grid; Fabricator (Deep-Space Propulsion) |
| `project_console` | machine block + item + block entity | one long-term science project; Fabricator (Deep-Space Propulsion) |
| `fusion_fuel_pellet`, `cryo_fusion_pellet` | items | 4,000,000 / 10,000,000 E |
| `gene_therapy_kit` | item | reward blueprint of the Bio-Genome Archive |
| `upgrade_fuel_recycler` | item (`UpgradeItem`), `Upgrade.FUEL_RECYCLER` (appended) | any craft, ×0.85 journey fuel; reward blueprint of the Advanced Propulsion Lab |
| `starhaven:fusion_coolant`, `starhaven:hub_seats` | block tags | |
| `starhaven_infra` | SavedData | hubs (versioned) |
| `research_project_comms_array`, `research_project_gravity_observatory`, `research_project_genome_archive`, `research_project_propulsion_lab` | research ids (rewards) | crew-shared |
| `fusion_power`, `transport_hub`, `project_comms_array`, `project_gravity_observatory`, `project_genome_archive`, `project_propulsion_lab`, `gene_therapy` | advancements | |
| `fusion_reactor`, `transport_hub`, `hub_mooring`, `science_project` | hints | |
| `fusion_power`, `transport_hubs`, `science_projects` | PDA handbook chapters | |
| `infra` | panel kind (pages `fusion`, `hub`, `project`) | |

