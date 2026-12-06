# Stage 6 — The Deep Space Update: completion report (0.6.0-stage6, 2026-12-02)

**Deliverables**
- `release/starhaven-0.6.0-stage6.jar` — the mod (Minecraft 1.21.1, Fabric Loader ≥ 0.16, Fabric API 0.116.x; the
  remapped production JAR, 85,789,250 bytes, sha256 `acbb6153d816ab0b560fda6521f8ce5128b4a41ec626019abfbfffb31e0207a5`).
- `release/StarhavenShaders-0.6.0-stage6.zip` — the optional Iris shader pack with a profile for every dimension and
  Distant Horizons support (2,126 entries, sha256 `1ad70ce0ba74d02a0a394e9303592060ef83eae900296382135c3c5f0a8e44a0`).
- Player guides: `docs/ODYSSEY_GUIDE.md`, `docs/STAGE6_CREATIVE_TEST.md`; server guide: `docs/SERVER_GUIDE.md`.
- Everything is committed locally (commit ids at the end). Nothing was pushed. Stage 7 was not started.

**Exact dependency versions used for the release tests**: Minecraft 1.21.1 · Java 21 (OpenJDK 21) · Fabric Loader
0.16.14 (production server), 0.19.2 (production clients and development) · Fabric API 0.116.18+1.21.1 · Loom 1.13.6 ·
optional clients: Sodium 0.8.13+mc1.21.1, Iris 1.8.14-beta.1+mc1.21.1, Distant Horizons 3.3.3 (shader workstream).

No world reset is needed. Existing 0.5.0 and 0.5.1 worlds load unchanged (data version 4, no `[migrate]` lines; the
new places appear on first visit). A world opened by 0.6.0 must not be opened by 0.5.x again (`SERVER_GUIDE.md`).

## What is in the game (✅ = implemented and exercised by a test in `TESTING.md`)
| Area | Result |
|---|---|
| The Odyssey | ✅ Built co-operatively at an orbital **Flagship Yard**: six stages (keel, hull, reactor, life support, drive, fit-out) of six Fabricator components from Sol and Halcyon materials, then a 20-minute build that counts only while someone is within 64 blocks. One authoritative record; a shell entity outside; a walkable interior inside. Never lands; shuttles carry people down. |
| Living aboard | ✅ Reactor (2 fuel → 400 E a second), life support (1 O₂ per person a second, 60 + 20 E per person), electrolyser (water → air), power and oxygen taps that put the ship's reserves on ordinary networks, medical station, berths and private lockers, roles (owner, captain, pilot, crew, guest), hydroponics, workshop, lab — all drawing on the real reserves. |
| Journeys | ✅ Orbit to orbit and between stars; the bridge's departure check names everyone away and every shuttle out; fuel charged once at departure; the journey advances only while someone aboard is online and resumes after a restart; arrival parks at a free point (or moors at a hub). |
| Hangar | ✅ Three bays under a hangar field open to space; assisted docking ("Odyssey *name* · Bay n" in Navigation), bay service from the ship's reserves, unloading fuel into the ship. |
| Journey sky | ✅ During any timed journey the place left recedes and the destination grows; between stars the stars streak (seen from the Odyssey's bridge and lounge on an interstellar crossing, `docs/screenshots/stage6_final/odyssey_interstellar_*`). |
| Galaxy and discovery | ✅ Galaxy map (charted / resolvable / unknown stars, route lines, plan mode). Deep-Space Observatory: routes to Elysian and Obsidian (2 Aether Crystals, 15 min), Nyx (20 min), and five deep-space places one survey at a time. |
| Propulsion | ✅ Fusion Drive (interplanetary cruise ×0.35, charge from the battery), Fold Drive Mk II (between stars ×0.65 time, ×0.3 fuel, 3,000 E per light year), engine page with real example journeys, multi-stop route plans (advisory, never flown automatically). |
| Elysian (85 ly) | ✅ Orbit + Zephyria (layered sky world, Updraft Turbine, Gossamer Glider), Aurora (breathable glowing forest, Vitalis Salve), Pelagia (tropical reefs, Wave Generator, Reef Tonic). |
| Obsidian (≈87 ly) | ✅ Orbit + Ferrus (metal world, Deep Drill on lodes), Tempest (a storm every 12 min, Lightning Harvester, Storm Capacitor), Infernum (fissures and radiant heat, Fissure Tap, Thermal Nozzle). |
| Nyx (≈113 ly) | ✅ Orbit + Noctis (eternal dusk, living light), Glacius (ice, Deep Cryo Plant, deep cold), Umbra (gravity wells, Gravimetric Generator, Gravimeter). |
| Deep space | ✅ Outer Belt Graveyard (freighter Brightwater, survey ship Lantern, gravity eddy), Threshold Station (reactor leak, arcing conduits, hull breach, signal), the seed ark Amaranth (seed vault, strange object), Ember Nebula (Cinder Rig, Nebula Gas Collector, plasma lattice), Erebus (black hole, Erebus Watch, Horizon Array, tidal zone). |
| Infrastructure | ✅ Fusion Reactor (up to 800 E/t following the load, pellets, coolant), transportation hubs (Odyssey mooring 40 blocks out, service from the station's own tanks and grid), four science projects. |
| Sense | ✅ 60 new sound events, 10 new music tracks, a sky profile per place, a shader profile per dimension. Never heard (no sound device). |
| Release audits | ✅ Every survival item obtainable without circularity (`ProgressionGameTests`), storage conservation (`ConservationGameTests`), id contract from the registries (`check_ids.py`), migration check (`migr6`). |

## The Odyssey in numbers
| | |
|---|---|
| Exterior | about 135 blocks long; 219-box model with lights, strobes and engine glow; drawn up to 1,024 blocks |
| Interior | **63 × 19 × 120** blocks, **two decks** (rooms 6 high; bridge 8; observation dome 10; hangar and engineering through both decks), built in 120 slices (one a tick, about 6 s) |
| Rooms | **26 room ids** (28 entries): bridge, navigation, forward hall, comms, lab, upper/lower corridors, medical, observation lounge, crew quarters ×2, galleries ×2, common room & galley, engineering catwalk; embarkation & airlocks, cargo bay, central hall, workshop, hydroponics, life support, vehicle bay, fuel storage, hangar stores & prep, hangar, reactor & main power, engineering |
| People | **12 berths** (bunk, private locker, plaque); no hard passenger limit — air is 86,400 O₂ (eight people for three hours) |
| Docking | **3 hangar bays**: bay 1 up to 7 blocks wide (Skylark, Kestrel, Condor), bays 2–3 up to 4 (Skylark, Kestrel); 3 vehicle charging pads |
| Reserves | 30,000 fuel (45,000 with a Fuel Pod) · 500,000 E battery (750,000 with a Battery Pack) · 86,400 O₂ · 1,024 water · 8 upgrade slots · fuel factor 3.0 |
| Getting around | 4 lifts, stairs, 11 deck-map terminals, 18 room-sign pictograms |
| Deck maps | `docs/art/odyssey_deck_lower.png`, `docs/art/odyssey_deck_upper.png` |

## Controls
- **Spacecraft** (Skylark, Kestrel, Condor): sit in the cockpit, **Navigation** to choose a destination (journeys are
  timed and server-run). *(Stage 6 as released: local flight inside one dimension, G / L. Retired in Stage 7K: G now
  ground-maneuvers a landed ship; pad trips, bay-to-bay hops, orbital repositioning and derelict hops are in
  Navigation's Surface tab — docs/STAGE7_AMENDMENT_FLIGHT.md.)*
- **Odyssey**: right-click the hull from a spacewalk to board; the **helm** or **Navigation Table** opens the bridge
  (Plot → Depart / Depart without them, Galaxy… for plans); **Comms Console** for people and roles; **Engineering
  console** for upgrades, fuel and the reactor; **Life-Support Core** for air and water; **Berth Plaque** to claim a
  berth; deck-map terminals; lifts: jump up, sneak down; airlock hatches to step outside.
- Rovers, exosuit, submersible and the habitat builder: unchanged (**R** rotates a habitat module).

## Travel mechanics
Destination-based, timed and server-authoritative (no manual interplanetary piloting): 20 s to orbit … 8–12 min to
Saturn within the Sun's system; between stars `20 min × (ly/40)^0.45` (Halcyon 20 min, Elysian about 28, Nyx about 32)
and `2,400 × √(ly/40)` base fuel; the Odyssey burns 3× a shuttle's base fuel. A crossing needs an interstellar-capable
vessel (Wayfarer or Odyssey), a star drive (Interstellar Drive or Fold Drive Mk II) and the pilot's knowledge of the
route. Journeys run through the transit lane, pause while nobody aboard is online and resume after restarts.

## Star systems and places (36 Starhaven places)
| Star | Places |
|---|---|
| Sol | Earth, Earth orbit, Moon, lunar orbit, Mars, Mars orbit, Mercury, Venus, asteroid belt, Jupiter orbit, Europa, Saturn orbit, Titan, Enceladus; deep space: Outer Belt Graveyard |
| Halcyon | Halcyon orbit, Viridia, Neridia, Aetheris, Vulkar; deep space: Threshold Station |
| Elysian (new) | Elysian orbit, Zephyria, Aurora, Pelagia; deep space: the ark Amaranth |
| Obsidian (new) | Obsidian orbit, Ferrus, Tempest, Infernum; deep space: the Ember Nebula |
| Nyx (new) | Nyx orbit, Noctis, Glacius, Umbra; deep space: Erebus |
Plus `vessel_interiors`. What every place is for: `PLANETARY_PURPOSES.md` (one row per destination: resources, base
advantage, production, power, science, long-term use; ⚠ marks the few with a weak purpose — the generic staging orbits
and Jupiter orbit). The deep-space places' purposes are in `STAGE6_DEEPSPACE.md` ("reason to go").

## Wildlife and plants (counted from the code)
| System | Species | Plants (wild and crops) |
|---|---|---|
| Europa (Stage 5) | 5 | — |
| Halcyon (Stage 5) | 12 | 19 |
| **Elysian** | **10** (windray, puffkin, plumehorn, shimmerhorn, glimmerkit, nightwisp, thornmaw, pearlback, sunskipper, shore strider) | **18** (Zephyria 6, Aurora 7, Pelagia 5) + 3 tree kinds |
| **Obsidian** | **6** (ore grazer, ferrowing, storm skimmer, coil snail, slag beetle, ember ray) | **9** (3 per world) |
| **Nyx** | **7** (lumenfly, duskhorn, gloomstalker, nocturne, rimeback, icewisp, voidskate) | **12** (Noctis 6, Glacius 3, Umbra 3) + gloomwood |
| **Total** | **40** (23 new) | **58** alien plants (39 new) |
All on the shared creature architecture: scannable, spawn naturally near players, never kept or produced unloaded;
none hostile beyond a warning (Aurora's Thornmaw is territorial).

## Science projects (Project Console)
Comms Array, Gravity Observatory, Genome Archive (Europa), Propulsion Lab: staged deliveries (atomic), a long powered
run that counts only while loaded, a crew-shared knowledge reward (e.g. the Fuel Recycler, the Gene Therapy Kit).

## Soundtrack and sound
10 new music tracks (41 in all, 121 min), 8 Stage 6 music pools (the Odyssey, the interstellar drive, the nine new
worlds, deep space), 42 Stage 6 effect events / 59 files, room acoustics aboard the Odyssey (`AUDIO.md`). Not heard.

## Counts (from the registries of the built game, against 0.5.1)
| | New in 0.6.0 | In all |
|---|---|---|
| Blocks | 186 (163 with an item) | 367 |
| Items (not block items) | 56 | — (483 items in all) |
| Entities | 24 (the Odyssey + 23 species) | 49 |
| Dimensions | 17 | 36 |
| Sound events | 60 | 213 |
| Advancements | 51 | 86 |
| Hint cards | 48 | 135 |
| Translation keys | 1,859 | 3,836 |
| GameTests | 107 since Stage 5 (83 → 190) | 190 |
Every id shipped in 0.1.0 … 0.5.1 is still registered.

## Testing (details, conditions and real numbers: `TESTING.md`, "Stage 6 … release testing (6J)")
| Test | Result |
|---|---|
| GameTests | **190/190** (twice in a row on the release code); 187/187 at the start of the round |
| Survival self-tests, fresh worlds | phases 1–6 **149/149**; grand tour **105/105**; road to Halcyon **16/16**; Odyssey loop **35/35** (+ a second run 35/35); after a restart **4/4** |
| World checks | Elysian 148/148, Obsidian 188/188, Nyx 227/227, Deep space 55/55, Infrastructure 23/23, Ores 111/111 (after a fix), Halcyon 23/23 |
| Progression audit | 475 survival items, **0 unobtainable**, no circular step |
| Conservation audit | every situation covered; one bug found and fixed (battery bank) |
| Migration | 0.5.0 survival world: phase 6 checks 5/5 + migration check 7/7; 0.5.1 world 7/7; 0.5.0 grand-tour world on the production server: 0 `[migrate]` lines, 0 errors, a production client aboard the old Wayfarer |
| Production server | release JAR + Fabric API on Fabric Loader 0.16.14, clean starts (2.5–4.2 s) and stops (all dimensions saved) |
| Production clients | joined; Sodium + Iris; shader pack in seven Stage 6 places with 0 shader errors |
| Real-client screenshots | 42 in `docs/screenshots/stage6_final/` (Odyssey interstellar journey and Elysian orbit 19, multiplayer 5, shaders 12, Sodium/Iris 4, migration 1, release JAR 1) |

**Bugs found by this release testing and fixed**
- A broken **Battery Bank** lost its stored charge (its loot table never copied it, since Stage 3).
- **Infernum** generated diamond ore at 16.6 blocks a chunk, beyond the world-ore rarity guard of 12 (now 8.4).
- The **shader ZIP** mapped none of the 17 Stage 6 dimensions (Overworld look in vacuum); the packager's lint failed.
- Harness: the ore world check's run directory still had the Stage 5 watchdog limit (one 60-s tick for 30 worlds); the
  migration check assumed more research than a 0.5.1 world's pilot had; a crop GameTest ticked before the light engine
  caught up (1 failure in about 9 runs).

## Multiplayer results (real production clients, scripted — no people)
Two production clients on one machine, both put aboard the same Odyssey during a journey: each saw the other aboard,
both walked (synthesized keyboard input), the journey advanced only while someone was aboard, Pilot2 disconnected and
reconnected exactly where he had stood, with both offline the journey paused (air and battery untouched), it resumed
when Pilot1 returned, and the Odyssey arrived at Earth orbit with fuel charged once. 0 errors.

## Performance (production server, 4 cores shared with the two software-rendered clients)
Two players aboard an Odyssey in transit with its machines running and a shuttle docked: **6.9 ms** mean tick (P95
9.3), 0.4 GB heap used, 1.6 GB process. One aboard, one generating new Noctis terrain, three other worlds force-loaded:
**9.5–9.8 ms** (P95 18), 0.6–0.7 GB heap, 1.8–1.9 GB process. Nobody online: 1.5 ms. Stage 6 terrain 18–45 ms per
chunk, deep-space sites 6–35 ms per chunk. Not measured: many players, long sessions.

## Known bugs and rough edges
- Ferrus' sky gradient shows banding with the shader pack on software rendering.
- The Odyssey's viewport glass glint marks read a little like rain against black space; the observation-lounge view
  along its width shows mostly the lounge (screenshots only; cosmetic).
- Under water on Pelagia the far view fades to the bright horizon colour (Elysian workstream note).
- Old generators of earlier stages (e.g. `generate_stage3_data.py`) rewrite `en_us.json` without the later keys if run
  on their own: run them only as `CLAUDE.md` describes and revert the lang file if they drop keys (noted at 6J).

## Deferred / not done (🛠, details in `NEXT_STEPS.md`)
Several real people on separate machines; a whole interstellar journey at 100 % with a client watching; a shuttle flown
into a real hangar under latency; audio heard by a person; shaders on a real GPU/macOS/Windows; Distant Horizons LODs of
the Stage 6 worlds in a client; GUI scales 1 and 4; balance felt by players; a late drive on Singularity Physics;
Uranus, Neptune, Triton and Pluto (4G); Stage 7.

## Local commits (branch of `claude/bold-maxwell-qebtye` at 3c382ba; nothing pushed)
| Commit | What |
|---|---|
| `28f0c2c` | release audits as tests (progression, conservation, migration check, id list) and the fixes they found (battery bank, Infernum ore) |
| `d950954` | Starhaven Shaders 0.6.0: a profile for each of the 17 Stage 6 dimensions; ZIP rebuilt |
| `22b2c0c` | real-client and production screenshots; crop GameTest waits for the light engine |
| `aaf818f` | `release/starhaven-0.6.0-stage6.jar` |
| the next commit | this report and the Stage 6 documentation (TESTING, PROGRESS, MASTER_DESIGN, ARCHITECTURE, NEXT_STEPS, DECISIONS 68–71, SERVER_GUIDE, STAGE6_CONTENT, ODYSSEY_GUIDE, STAGE6_CREATIVE_TEST, CLAUDE.md) |
The Stage 6 workstreams' own commits are on `claude/bold-maxwell-qebtye` up to `3c382ba`; the 0.5.1 hotfix is on
`hotfix/0.5.1` (`release/starhaven-0.5.1-stage5.jar`).
