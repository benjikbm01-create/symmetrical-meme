# Running Starhaven on a dedicated server

Starhaven is a Fabric mod for Minecraft Java **1.21.1**. It runs on a plain Fabric dedicated server; every player needs
the same Starhaven version (the client and server exchange Starhaven packets and registries).

## Versions
| Component | Version |
|---|---|
| Minecraft | 1.21.1 |
| Java | 21 (Temurin or any OpenJDK 21) |
| Fabric Loader | 0.16.x or newer (developed and tested on 0.19.2) |
| Fabric API | 0.116.x for 1.21.1 (tested: 0.116.18+1.21.1) |
| Starhaven | `release/starhaven-0.5.1-stage5.jar` (this release; hotfix of 0.5.0) |

Optional on clients only: Sodium (tested 0.8.x), Iris (tested 1.8.x) and the Starhaven Shaders pack
(`release/StarhavenShaders-0.5.0-stage5.zip`, see `docs/SHADERS.md`). Do not put client-only mods in the server's
`mods/` folder.

## Install
1. Download the Fabric server launcher for 1.21.1 from fabricmc.net (or run the installer with `server -downloadMinecraft`).
2. Start it once to create the folders, accept `eula.txt`.
3. Put `fabric-api-0.116.x+1.21.1.jar` and `starhaven-0.5.1-stage5.jar` into `mods/`.
4. Start: `java -Xms4G -Xmx8G -jar fabric-server-launch.jar nogui`.

On first start Starhaven writes `config/starhaven.properties` (oxygen balance: suit tiers, tanks, vehicle and ship
reservoirs, generator rate, storage tank sizes, refill rates; Stage 5: `travel.time_percent` (journey length, 100 =
the real 20 s … 20 min), `capstone.time_percent`, `oxygen.habitat.breathable_percent` (30), `client.overworld_sky`). Edit and restart to change them; clients receive the
server's values when they join, so their HUD and tooltips always match.

## Memory and performance
- Starhaven adds 19 places (Earth orbit, the Moon and its orbit, Mars and its orbit, Mercury, Venus, the asteroid
  belt, Jupiter orbit, Europa, Saturn orbit, Titan, Enceladus; Stage 5: Halcyon orbit, Viridia, Neridia, Aetheris,
  Vulkar) plus `vessel_interiors` (Wayfarer interiors and the transit lane ships cross during journeys). A dimension only uses memory and CPU while a player
  (or a ship's short arrival ticket) keeps chunks loaded there; nothing is loaded permanently.
- Machines, habitats and vessels pause when their chunks unload (no offline production).
- Recommended heap: **4 GB** for 1–4 players, **6–8 GB** for 5–15 players exploring different worlds at once,
  **10 GB** if you pregenerate large areas or host 20+ players.
- Measured on 4 cores (`docs/TESTING.md`):
  - Terrain generation: 10–57 ms per chunk on every Starhaven world (Mars 40). Vanilla's Overworld on the same
    machine: about 50.
  - Heap: 0.6–1.8 GB while one player's worth of areas generated across all destinations.
  - Start-up: about 3 s.
  - The figures for many players are an estimate, not a measurement.
- Use `view-distance=10` and `simulation-distance=8` (or lower) for larger groups; new worlds generate more chunks than
  Earth because players spread across many planets.

## Pregeneration (optional)
Starhaven's own landing logic generates only a handful of chunks at each arrival. If you want smoother first visits on
a busy server, pregenerate around the origin of each dimension with any Fabric pregenerator (for example Chunky):
`chunky world starhaven:mars`, `chunky radius 1000`, `chunky start` — repeat for `starhaven:moon`, `starhaven:mercury`,
`starhaven:venus`, `starhaven:asteroid_belt`, `starhaven:europa`, `starhaven:titan`, `starhaven:enceladus`. Orbits
(`*_orbit`) are empty space and need no pregeneration. Every destination has an abandoned site 100–160 blocks from its
origin, so a radius of 500 already covers the first expedition.

## Backups
Stop the server (or run `save-off` then `save-all flush`) and copy the **whole world folder** — Starhaven keeps data in
several places that must stay together:
- `world/data/starhaven_world.dat` (versions that opened the world), `starhaven_space.dat` (stations, docks, vessels),
- `world/dimensions/starhaven/*/data/starhaven_habitats.dat` (habitats per dimension),
- the dimensions themselves under `world/dimensions/starhaven/`,
- player data (`world/playerdata`, Starhaven's attachments live inside it).
Keep at least the backup taken right before every Starhaven update.

## Updating Starhaven
1. **Back up first** (above). Keep that copy until you are sure the update is good.
2. Replace the old JAR in `mods/` with the new one (never keep two Starhaven JARs).
3. Start the server and read the log. Starhaven logs every one-time data upgrade as `[migrate] …` lines, for example
   `[migrate] player Alex v0 -> v4: suit 900 ticks -> 300 O2, 2 tank(s) converted` or
   `[migrate] ship … v0 -> v4: cabin reservoir initialised to 1800 O2`.
4. Each world records which Starhaven versions opened it (`starhaven_world.dat`); older data upgrades as it loads,
   once — chunks and players nobody visits keep their old data until they are next loaded, and convert then.

### What the 0.5.1 hotfix changes
0.5.1-stage5 is a **drop-in replacement** for 0.5.0-stage5: swap the JAR on the server and on every client (players
must use the same version), nothing else. No saved data changed meaning (data version stays 4, no `[migrate]` lines),
no ids changed; the world's history gains `0.5.1-stage5 (data 4)`. Rolling back to 0.5.0 is safe. What players notice:
- Landing in local flight (L, or touching down by hand) no longer shakes the camera, puts the view under the ground or
  makes the world lag until a relog; pressing L stops the ship where it is, then it descends.
- L lands even when vanilla's Advancements key is also on L (while seated in a spacecraft the flight keys win).
- The cockpit's Navigation works after landings on long-running servers (it said "sit in the pilot seat" once entity
  ids passed 32767).
- During journeys the sky shows the place left receding and the destination approaching (shuttles and Wayfarers).
  Wayfarer records gain an optional `TransitFrom` key; records without it (from 0.5.0) simply show the destination only
  until their next journey.
- The Fabricator turns Salvaged Components into circuit boards (3 → 2) or iron ingots (2 → 3) once wreckage is scanned.
- The Kestrel is a little bigger with a real passenger seat (no more passenger inside the cabin wall); crews show through
  ship glass. Same entity, size class and pad footprint, so parked Kestrels need nothing.

### What the 0.5.0 (Stage 5) update changes in existing worlds
Nothing is converted: no saved data changed meaning (the data version stays 4, so there are no `[migrate]` lines),
new fields have safe defaults, and the world's history gains `0.5.0-stage5 (data 4)`. What players notice:
- Recovery Beacons stay in inventories but no longer teleport; using one salvages it into 4 iron, 2 redstone and an
  ender pearl.
- Journeys now take time (see `travel.time_percent`); a ship that was mid-flight at the update arrives on load.
- Docking ports placed before the update have no owner and stay public; the first player to change a port's access
  becomes its owner.
- A habitat is breathable from 30 % air; rooms that were nearly empty say "Thin air" until a distributor fills them.
- Battery Banks, Fuel Cells, Water Extractors and Atmospheric Processors now join the power grid of the blocks they
  touch (they did not before), so some bases' grids merge.
- New dimensions (Halcyon) are created on first visit; existing dimensions are unchanged. A destination's abandoned site
  near the origin now also appears where it had been skipped, in chunks not generated yet.
Tested on a copy of a Stage 4 world: `docs/TESTING.md`.

### What the 0.4.0 (Stage 4) update changes in existing worlds
- Oxygen is now counted in O₂ units (1 unit = 1 second of breathing) and is finite. Breathable rooms, ships and
  vehicles no longer refill suits for free.
- Players: the suit keeps the same fraction of its supply, and never less than half (no one steps out to a surprise).
  Old oxygen tanks convert in proportion (a full old tank is a full new tank).
- Ships, vessels and vehicles that existed before get **half** of their new air reservoir, once.
- Habitats keep the air they had. From now on, air only reaches a habitat through an Oxygen Distributor on an oxygen
  network fed by Oxygen Generators (water + power) or storage tanks. Existing Oxygen Generators keep working but need
  water off Earth (the old tank slot moves to the new tank slot automatically).
- Emergency Shelter Packs convert their charge; new packs are made empty and charged at a Suit Refill Station.
Players should build a Distributor and a Refill Station in their bases soon after updating.

## Rollback
Starhaven never lowers a world's recorded data version. If a world was opened by a **newer** Starhaven and you start an
older one, the log shows a large error box telling you to restore your backup — downgrading is not supported and
can lose data (for example oxygen counted in the new units would be read as old ticks). To roll back:
1. Stop the server.
2. Replace the world folder with the backup you made before updating.
3. Put the old Starhaven JAR back in `mods/`.
4. Start the server.

## Troubleshooting
- *"Mismatched mod list" when joining* — the client's Starhaven or Fabric API version differs from the server's.
- *A player cannot breathe anywhere after the update* — build an Oxygen Distributor in the base (habitats no longer
  refill suits); use a Suit Refill Station. A charged Oxygen Candle (Fabricator) gives 90 seconds in an emergency.
- *Lag spikes on first visits to a new planet* — pregenerate (above), or lower `view-distance`.
