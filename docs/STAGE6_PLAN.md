# Stage 6 — The Deep Space Update: plan and workstream contracts

Version `0.6.0-stage6`. This file is the shared contract between the Stage 6 workstreams. ✅ = done, 🛠 = planned.
It is updated as checkpoints land; the final state is in `PROGRESS.md` and `STAGE6_REPORT.md`.

## Checkpoints
| | Checkpoint | Owner |
|---|---|---|
| 6A | ✅ Audit, star table (`Planets.Star`), route research per star, version bump | lead |
| 6B | ✅ Odyssey interior and exterior art (two decks, 26 handcrafted rooms, 12 berths, 3 bays, decor, deck maps, model), merged with O-sys | workstream **O-art** |
| 6B/6C | ✅ Odyssey systems: construction, record, journeys, hangar bays, resource taps, roles, tests (O-sys branch; stubs of the O-art files until the merge) | workstream **O-sys** |
| 6D | Galaxy map, star discovery (observatory) ✅ (`STAGE6_GALAXY.md`); propulsion (Fusion Drive, Fold Drive Mk II, engine page), multi-stop route plans ✅ (`STAGE6_PROPULSION.md`) | workstreams **Galaxy**, **Propulsion** |
| 6E | Elysian: Zephyria, Aurora, Pelagia ✅ (`STAGE6_ELYSIAN.md`) | workstream **Elysian** |
| 6F / 6G | ✅ Obsidian (Ferrus, Tempest, Infernum), Nyx (Noctis, Glacius, Umbra) (`STAGE6_OBSIDIAN.md`, `STAGE6_NYX.md`) | workstreams **Obsidian**, **Nyx** |
| 6H | ✅ Deep space: derelicts, abandoned station, nebula, black-hole observation zone, anomalies (`STAGE6_DEEPSPACE.md`) | workstream **Deep Space** |
| 6I | ✅ Infrastructure: Fusion Reactor, orbital transportation hubs (Odyssey mooring, station service), four science projects, planetary purposes audit (`STAGE6_INFRA.md`, `PLANETARY_PURPOSES.md`) | workstream **Infrastructure** |
| 6J | ✅ Audio, music, journey sky, shader profiles, full release testing, production packages (`TESTING.md`, `STAGE6_REPORT.md`) | lead |

## Architecture decisions (also in DECISIONS.md)

### The Odyssey is a vessel
The Odyssey is `ShipClass.ODYSSEY` (appended: ordinals and ids of existing classes never change). It uses the
Wayfarer's proven architecture: one `VesselRecord` in `SpaceData` is the only authority (place, journey state, fuel,
energy, oxygen, water, upgrades, owner); the exterior is a shell entity that mirrors the record; the walkable interior
is a cell of `starhaven:vessel_interiors` (`x = cell × 128`, `y = 64`, `z = 0`), furnished once
(`interiorBuilt`), never regenerated, and never shared: each Odyssey gets its own cell.

- **Never lands.** It travels between orbits (and, from 6H, deep-space destinations). It parks at a free point in the
  orbit dimension (no pad); shuttles carry people down.
- **Moves nothing physically.** A journey changes the record; the interior stays where it is, so people, blocks,
  containers and shuttles parked in its hangar all travel with it by construction. Nothing else moves with it.
- **Windows** show the sky of the record's place, or the transit sky while travelling (vessel windows already do this).
- **Journeys** advance only while someone aboard is online; saved and resumed after restarts (as Stage 5 journeys).
- **Life support** is the record's oxygen, drawn per person aboard each second, while energy lasts. No free air.
- **Ship taps** connect the record to ordinary Starhaven networks inside the interior, conserving everything:
  a *power tap* moves record energy into the interior power grid on demand and charges the record from interior
  generators; an *oxygen tap* moves interior O₂ network output into the record's air and fills interior tanks from it.
  So the interior's ordinary machines (fabricator, research station, hydroponic trays, oxygen generator, battery banks,
  refill stations) work aboard and draw on the ship's real reserves.
- **Hangar bays** are ordinary `DockingPortBlockEntity` docks inside the interior, registered with a vessel link
  (`Dock.vessel`, default −1). Their place for travel is the Odyssey's current place, so a shuttle docked in the hangar
  "is" wherever the Odyssey is, and navigation lists "Odyssey *name* · Bay n" wherever the Odyssey is. Bays are open to
  space above (a non-solid hangar field), so the ordinary ascent/descent works. Bay ports service docked craft from the
  record's reserves at a limited rate, only when switched on, and say so.
- **Roles**: owner, captain, pilot, crew, guest (record map). Helm journeys: owner/captain/pilot. Ship modification
  (breaking/placing in the cell): crew and up. Private lockers and berths: their claimant. Guests can walk and use shared
  rooms.
- **Protection**: hull, windows, the hangar field and the essential system blocks (helm, taps, life-support core,
  reactor, bay ports) cannot be broken in survival; everything else is ordinary blocks.
- **Construction**: at an orbital Flagship Yard in stages (keel, hull, reactor, life support, drive, fit-out), each a
  few fabricated components from Sol and Halcyon resources delivered by anyone (co-operative), then a build period that
  runs only while players are near. Nothing from Stage 6 destinations is required (no circular progression).

### O-sys status (workstream branch)
- ✅ `ShipClass.ODYSSEY`, record fields, shell `starhaven:odyssey`, Flagship Yard + six components, fit-out at the
  anchors, taps, reactor, life support, bridge with departure check, journeys (pause, restart, alternate parking),
  hangar bays (travel place, assisted docking, diversion, bay service, hangar local flight), roles, berths and lockers,
  protection, PDA chapters, hints, advancements. Tests: GameTests `Stage6OdysseyGameTests` and self-test phases 8/8b
  (see TESTING.md). Details: `STAGE6_CONTENT.md`, `ODYSSEY_GUIDE.md`, DECISIONS 52–57.
- ✅ Merged with O-art: O-art's generated `OdysseyLayout`, `OdysseyInterior` (ticked build from `interior.gz`),
  `OdysseyRenderer` + `OdysseyGeometry` replaced the stubs; `OdysseyClient` combines both sides; the fit-out fills only
  the functional anchors; GameTests (both Odyssey suites), phases 8/8b and live-client screenshots re-run on the real
  interior (TESTING.md, "Odyssey merge").

### O-art status
- ✅ Interior 63 × 19 × 120 (two decks, 26 room ids, 12 berths, 3 bays, 4 lifts), decor blocks, deck-map terminals
  and screen, the exterior model and renderer, generators (`generate_odyssey*.py`, `generate_odyssey_decor_data.py`).
  Details: `STAGE6_ODYSSEY_INTERIOR.md`, ids in `STAGE6_CONTENT.md`.

### Workstream contract: O-art ↔ O-sys
Both create classes in `com.starhaven.odyssey` (common) and `com.starhaven.client.odyssey` (client). To merge cleanly:

1. **`com.starhaven.odyssey.OdysseyLayout`** is *generated by O-art* (`tools/art/generate_odyssey.py`). O-sys writes a
   hand-made stub with exactly this API (placeholder positions in a plain box) and accepts O-art's file at the merge.
   All coordinates are local to the cell origin (`VesselRecord.cellOrigin()`), `x` across the ship (0 = starboard
   wall), `z` along it (0 = bow), `y` up from the lower deck floor.
   ```java
   public final class OdysseyLayout {
       public static final int W, H, L;                       // bounding box of the interior
       public static final int[] DECK_FLOOR_Y;                 // floor y of each deck (index 0 = lower deck)
       public record Anchor(int x, int y, int z, net.minecraft.core.Direction facing) {}
       public record Bay(int number, Anchor port, int maxWidth, Anchor pad) {}           // hangar docking ports
       public record Berth(int number, Anchor bunk, Anchor locker, Anchor plaque) {}     // claimable crew rooms
       public record Room(String id, int deck, int x0, int z0, int x1, int z1, int colour) {}  // deck map, acoustics
       public static final Anchor BOARDING;                    // where you stand after boarding
       public static final java.util.List<Anchor> AIRLOCKS;   // hatches (vessel_hatch) to step outside
       public static final Anchor HELM, NAV_TABLE, COMMS, ENGINEERING, LIFE_SUPPORT, REACTOR, LAB, MEDICAL;
       public static final java.util.List<Anchor> POWER_TAPS, OXYGEN_TAPS, DECK_MAPS, STATUS_DISPLAYS, VEHICLE_PADS;
       public static final java.util.List<Bay> BAYS;
       public static final java.util.List<Berth> BERTHS;
       public static final java.util.List<Room> ROOMS;
       public static java.util.Optional<Room> roomAt(int x, int y, int z);
   }
   ```
2. **Interior build**: O-art owns `odyssey.OdysseyInterior` (`ensure(ServerLevel, VesselRecord)`, spread over ticks,
   sets `interiorBuilt` when done) which places structure, decor and existing Starhaven blocks, leaves every anchor
   air, then calls `OdysseyInterior.FITOUT` (a `java.util.function.BiConsumer<ServerLevel, BlockPos /*origin*/>`,
   default no-op) once. O-sys sets `FITOUT` to place its functional blocks at the anchors. O-sys's stub
   `OdysseyInterior` has the same public API.
3. **Exterior**: O-sys registers the entity `starhaven:odyssey` (shell) and its client renderer registration;
   O-art owns `client.odyssey.OdysseyRenderer` (constructor `(EntityRendererProvider.Context)`, renders any `Entity`
   from position/yaw and the synced state int from `OdysseyRenderer.STATE` hook) and the generated model. O-sys writes a
   stub renderer with the same constructor.
4. **Registrations are split**: O-art registers decor blocks in `odyssey.OdysseyDecor` (`init()`), O-sys functional
   blocks/items in `odyssey.OdysseyBlocks`/`OdysseyItems` (`init()`). Each adds one line to `Starhaven`.
5. **Generated text and assets go through each workstream's own scripts**, which merge into shared files idempotently:
   O-art `tools/art/generate_odyssey.py` + `tools/data/generate_odyssey_decor_data.py`; O-sys
   `tools/art/generate_textures_stage6.py` + `tools/data/generate_stage6_data.py`. After a merge the lead reruns them.
6. **Neither workstream commits `release/*.jar`** (binary conflicts); the lead rebuilds after each merge.

### Star systems
`Planets.Star` (6A ✅): `sol`, `halcyon` (40 ly, unchanged), `elysian`, `obsidian`, `nyx` with galactic positions. A
planet belongs to the star named by its `system()` (any non-star system id is the Sun's). Crossing between stars:
time `20 min × (ly/40)^0.45`, fuel `2,400 × √(ly/40)` (Halcyon unchanged). Each star's route is the research
`research_route_<star>` (Halcyon keeps `research_interstellar_route`); 6D adds how it is learned.

New systems follow the Halcyon pattern: a package per system (`com.starhaven.elysian` …), an orbit + three worlds,
data generators per system, biome/terrain/features, plants, creatures in the shared creature architecture, ores in
`tools/data/vanilla_ores.py`, sky profiles, PDA chapters, hints, advancements, GameTests and a world check.

## Permanent rules (unchanged)
Registry ids never renamed or removed; `StarhavenDataVersion` on every store; migrations tested on copies of a Stage 5
world; no NPC crew, no tasks or impostors, no automated interplanetary cargo, no remote management, no unloaded or
offline production, no permanent chunk loading, no seamless planetary transitions; common code never touches client
classes; original assets only; honest testing.
