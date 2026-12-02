# Stage 6 content contract — The Deep Space Update (Odyssey systems, workstream O-sys)

Exact identifiers (namespace `starhaven`) added by workstream O-sys in Stage 6 (0.6.0-stage6). Same rules as the
earlier contracts: these ids are permanent (never renamed or removed; retired things stay registered).
✅ = registered and covered by a test (GameTest `Stage6OdysseyGameTests` and/or the phase 8/8b self-test), 🛠 = planned.
O-art's decor blocks, deck maps and the generated interior/exterior are listed by O-art.

## Ship class
| id | what | notes |
|---|---|---|
| `ShipClass.ODYSSEY` (saved id `odyssey`, appended) | ✅ the expedition flagship | 30,000 fuel, 500,000 E battery, 86,400 O₂ air (`oxygen.ship.odyssey`), 1,024 water, 8 upgrade slots, fuel factor 3.0 (Wayfarer 1.6), never lands, interstellar-capable with the Interstellar Drive |

## Entity
| id | what |
|---|---|
| `odyssey` | ✅ the Odyssey's exterior shell (`OdysseyEntity`): mirrors the `VesselRecord`, stale copies remove themselves, 24 × 14 click box, not pushable, no collision |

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

Reused at the anchors (existing ids): `helm_console`, `engineering_console`, `vessel_hatch`, `research_station` (lab),
`status_display`, `vehicle_charging_pad`, `bunk`, `locker`, `docking_port` (hangar bays, registered with `Dock.vessel`).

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
