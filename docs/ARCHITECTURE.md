# Starhaven — architecture

Fabric 1.21.1, Java 21, Mojang mappings + Parchment. Only dependency: Fabric API. Package `com.starhaven`.

## Entry points
- `Starhaven` (common): registries, networking, ticking hooks (habitats once a second per level, power grids).
- `client.StarhavenClient`: screens, HUD, builder preview, Moon sky, shuttle renderer.
- `src/gametest` (dev only, not in the JAR): `StarhavenGameTests`, `WorldSelfTest` (dedicated-server loop),
  `ClientShots` (real-client screenshots).

## Packages
| Package | Responsibility |
|---|---|
| `world` | `Planet`/`Planets` (Earth, Moon: breathable, gravity, sunlight, fuel costs), `MoonTerrain` (crater density function + `crater_ice` feature). Moon worldgen is data-driven (`data/starhaven/worldgen`, `dimension`, `dimension_type`). |
| `survival` | `PlayerData` (attachment: suit oxygen, discoveries, hints, welcomed), `Oxygen` (suit → tanks drain order, refill), `Breathing` (ATMOSPHERE / HABITAT / COCKPIT / VACUUM), `SurvivalTicker` (once a second: breathe, vacuum damage, gravity attribute modifiers, welcome PDA). |
| `power` | `PowerNode` (block entity contract), `PowerGrid` (BFS over `#starhaven:power_conductors`, generation → consumers → batteries), `PowerGrids` (per-level cache invalidated by a version counter when conductors change). Nodes in unloaded chunks are skipped, so nothing runs while unloaded. |
| `machine` | `PoweredBlockEntity` base + Solar Panel, Battery (charge kept on the item), Fuel Refinery, Oxygen Generator; their menus. |
| `habitat` | `ModuleType` (Room, Corridor, Airlock, Observation: size, ports, air capacity, cost), `ModuleLayout` (pure geometry: local ↔ world for 4 rotations, cells, ports), `HabitatModule`, `HabitatManager` (SavedData per dimension: modules, links, oxygen, airlock cycles, breaches, status), `HabitatBuilder` (pure planning shared by client preview and server; build, deconstruct with refund, repair). `ModuleLayout.style` picks a hull variant per position (Stage 3.5 looks, `block/HabitatStyleBlocks`; see STAGE3_CONTENT.md). |
| `ship` | `SkylarkEntity` (state machine LANDED → LAUNCHING → TRANSIT → ARRIVING → LANDED, fuel, 18-slot cargo, landing sites per planet), `LandingSites`, `CockpitMenu`. |
| `fabricator` | `FabricatorRecipe(s)` (code-defined, categories, discovery unlocks), `Fabrication` (server-validated, all-or-nothing craft from inventory). |
| `discovery` | `Discoveries`: scannable block types and what scanning unlocks. |
| `guide` | `Hints`: first-time contextual hint cards (sent to the HUD, kept in the PDA). |
| `item`, `block`, `registry`, `network` | Items/blocks, registration, payloads (fabricate, launch, select module, open cockpit; environment, hints, habitat sync, transit). |
| `client` | `UiTheme` (programmatic white-panel UI), screens, `hud` (oxygen/air, scanner ring, hint cards, transit overlay, builder HUD), `BuilderPreview` (world-space ghost box), `sky.MoonSky`, `ship` (generated `ShipGeometry`, renderer). |

## Stage 2 packages
| Package | Responsibility |
|---|---|
| `space` | `SpaceData` (world-wide SavedData on the Overworld: stations, docks, vessels), `Station`, `Dock`, `Docks` (pad geometry, connected tanks, docked ships), `Stations` (founding), `ShipClass`/`ShipStats`/`Upgrade`, `Destination`, `Travel` (destination list, costs, arrival with fallbacks), `Shipyard`, `Panels` (server side of the panel screens), `VesselRecord`/`Vessels`/`WayfarerEntity`/`Interiors` (the walkable vessel). |
| `science` | `Research` (sample → unlock), `Observatory` (telescope), `Sites` (deterministic lunar sites + their world-gen feature + terminal looting). |
| `furniture` | `Furniture` (sit, rest, status), `SeatEntity`. |
| `survival` | adds `Suits` (chestplate modules), EVA/cold/helmet lamp in `SurvivalTicker` (radiation removed in Stage 7; `RadiationRetired` converts old gear). |
| `mixin` | `CropBlockMixin`: crops accept Hydroponic Trays; on airless worlds crops grow only in breathable air. |

### Places and travel
`Planets` has four places: Earth, Earth orbit, the Moon, lunar orbit (orbits are void dimensions `starhaven:earth_orbit` /
`starhaven:lunar_orbit`, zero gravity, always sunlit). A journey goes to a `Destination`: a planet's surface (remembered
landing site), a docking port (any dimension), or "new station" (needs an Orbital Station Kit in a shuttle's hold).
`Travel.options` builds the navigation list for a ship (cost = base route table × class factor × upgrades; same-body
hops are cheap); `Travel.arrive` resolves the landing point at the end of the ascent and never fails (blocked pad →
another dock → open ground; an orbit with no free dock → the planet below).

### Stations and docks
A station is a `Station` record (id, name, orbit, centre) plus ordinary world blocks: its core is a locked FOUNDATION
habitat module with one docking port. Docking ports register a `Dock` (name, dimension, position, facing, station) when
placed and unregister when broken; the `DockingPortBlockEntity` is the live part (connected tanks within 8 blocks,
charging vessels from the power grid, lit while a ship is docked). Ships park on the pad in front of a port, side-on.
Nothing is force-loaded: navigation lists docks from `SpaceData` without loading them.

### The Wayfarer (walkable vessel)
- **`VesselRecord`** in `SpaceData` is the single authoritative state (place, flight state, fuel, battery, hull,
  upgrades, interior cell, current shell UUID). `Vessels.tick` runs every vessel's flight from the record, so it flies
  while the crew walks around inside and nothing outside is loaded.
- **The exterior** is a `WayfarerEntity` shell that only mirrors the record. On departure the old shell is removed if
  loaded, the record's shell UUID changes, and a stale shell that loads later sees it is not current and removes
  itself: there is never more than one vessel.
- **The interior** is a fixed 11×7×23 cell (`x = cell × 128`) in the void dimension `starhaven:vessel_interiors`,
  furnished once (`Interiors`). Walls are unbreakable; anything inside is ordinary blocks/containers and persists like
  any chunk. Breathing there needs the vessel's battery (life support: 1 E/t while anyone is aboard).
- **The hatch** puts you beside the shell wherever the record says the vessel is now (refused while in flight).

### Screens
Inventory screens use menus (cockpit, refinery, oxygen generator, research station, crystallizer). Navigation, docking
port, shipyard and engineering are "panels": the server sends `PanelData(kind, NBT)`, the client sends
`PanelAction(kind, ref, action, arg)`, `Panels` validates distance/seat/aboard and refreshes the open screen.

### Lunar sites
`Sites.siteOf(seed, cell)` gives one site per 320×320 cell (kind and position from the seed); the `starhaven:lunar_site`
feature builds it when its chunk generates. The telescope uses the same function to point at the nearest unvisited
site, so no site registry is needed.

## Stage 3 packages
| Package | Responsibility |
|---|---|
| `world` | adds `MarsTerrain` (height density function from continent/erosion/canyon/latitude/volcanism noises; `region()` classifies a column into one of six regions) and the `starhaven:mars` biome source that reads the same climate, so terrain shape and region always agree. `Planets` now has six places (+ Mars, Mars orbit) and a 6×6 fuel table. |
| `mars` | `MarsWorld` (features: boulders, sites; cold rules), `MarsSites` (one site per 256×256 cell; in every 2×2 block of cells one each of survey station, mining rig, cargo lander, and an unfinished habitat or buried lab), `MarsWeather` (SavedData on the Mars level: CALM → WARNING → STORM → CLEARING; paused with nobody on Mars; synced by the `Weather` payload), `ClientWeatherView`. |
| `vehicle` | `VehicleEntity` (shared base: battery, cargo, 3 upgrade slots, headlights, charging flag, seat from `VehicleSeats`, `CockpitVehicle`), `RoverEntity`, `ExosuitEntity`, `VehicleControls` (client input → `VehicleControls.Input`), `VehicleMenu`, `VehicleUpgrade`, `Garage` (console, `near()`), `ChargingPadBlock(Entity)`, `VehicleKitItem`, `PackedVehicleItem`, `PowerCellItem`. |
| `explore` | `Detector` (nearest target block using palette checks per section), `ResourceDetectorItem`, `Waypoints` (beacons, habitats, vehicles, ships, docks, visited sites → compass and PDA map), `SurveyBeaconBlock(Entity)`, `ShelterPackItem`/`ShelterCoreBlock(Entity)`, `Jetpack`. |
| `machine` | adds `ProcessMachine` (shared menu/status base), `WaterExtractorBlockEntity`, `AtmosphericProcessorBlockEntity`, `FuelCellBlockEntity`; `BatteryBlockEntity` gains per-block capacity (Battery Bank). |
| `advancement` | `Milestones.award(player, id)`: advancements with a single impossible criterion granted from code. |
| `client.stage3` | `Stage3Client` (input, receivers, jetpack thrust, dust particles, storm sound), `Stage3Hud` (vehicle panel, storm banner, compass, detector readout, jetpack gauge), `VehicleScreen`, `BeaconScreen`; `client.vehicle.VehicleRenderers`; `client.sky.MarsSky`. |
| `mixin.client` | `CameraMixin` (third-person distance per vehicle), `FogRendererMixin` (Mars storm fog), `MinecraftMusicMixin` (storm/habitat music on Mars). |

### Vehicles
Movement is boat-style: the controlling client moves the entity from its input (`VehicleControls.Input`) and the
server accepts the position; the server charges energy from the position change each tick and stops a flat vehicle.
State (energy, upgrade mask, headlights, charging) is synced entity data; cargo and upgrades are containers saved in
the entity NBT. Packing (`VehicleMenu.BUTTON_PACK`, only near a Garage Console, needs Vehicle Logistics) writes the
whole NBT into a `PackedVehicleItem`'s custom data and discards the entity in the same tick; unpacking spawns it from
that data. Upgrade slots are editable only in garage mode (a Garage Console within 10 blocks).

### Mars travel and fuel
`Travel.marsProblem()` explains why a Mars destination is unavailable (research, fuel capacity, Heat Shield for the
surface). The navigation entry carries a `note` with the cost of the way home. Fuel on Mars comes from the Atmospheric
Processor (needs open sky, power and water; 100 fuel per 4 water) feeding canisters or an adjacent Fuel Storage Tank.

### Cockpit standard (3A)
Every seated vehicle implements `CockpitVehicle` (seat offset, `cameraDistance()`). Seats are generated from model
geometry by `tools/art` (`CockpitSeats.java`, `VehicleSeats.java`), and the generator refuses to write a model whose
seated eye fails `check_cockpit` (eye clearance 2.5 texels, forward cone ±24° yaw / −10…+20° pitch and side cones
through glass only, head clearance). Every seat, pilot and passengers, also passes `check_occupants` (the seated
player's head, torso, arms and legs clear of hull and glass, occupants apart, passengers able to see out; 0.5.1).
Glass is a separate model group drawn with `ShipGlassRenderType` (`entityTranslucentCull` without depth writes, so
occupants show through it whatever order entities are drawn in).

## Stage 7 — shader packs and Distant Horizons
| Class | Role |
|---|---|
| `compat.dh.DhCompat`, `EmptyWorldGenerator` | Distant Horizons (compile-only API, loaded only when DH is present): empty-air world generator for layerless superflat void dimensions (Earth orbit, vessel interiors) (no rough-surface water), no LOD rendering in `vessel_interiors`, no DH cloud objects in Starhaven dimensions |
| `client.compat.ShaderPacks` | Iris through reflection: is a *foreign* pack (not Starhaven Shaders) active? |
| `client.compat.IrisSpacePipelines`, `mixin.iris.IrisPipelineMixin` (+ `IrisMixinPlugin`, `starhaven.iris.mixins.json`) | Stage 7A sky fixes: Iris builds a Starhaven dimension's pipeline from a second copy of the foreign pack with per-dimension overrides (airless: no clouds, light shafts, fog, aurora, pack stars; with air: no clouds); sky bodies drawn in the pack's moon stage there (DECISIONS 92, 93). The mixin targets Iris by name and is applied only when Iris is installed |
| `mixin.client.ClientLevelSkyColorMixin`, `CelestialRenderer.packSkyColour` | for a foreign pack, a Starhaven world's `skyColor` is its own sky (packs build their sky and ambient from it) |
| `getCloudHeight()` of every Starhaven `DimensionSpecialEffects` | 10,000,000 for a foreign pack (its clouds out of sight), NaN otherwise |
| `CelestialRenderer.beginFlat` | untextured sky geometry (atmosphere shells, lightning, journey streaks) drawn as textured with a white texel so packs keep it (`gbuffers_skytextured`) |
| `client.sky.celestial.SkyLight` | Stage 7A: the light of planets and moons as lookup textures (night-side darkness by n·sun and ambient, atmosphere haze by n·sun and fresnel, the back-lit rim), because packs read sky vertex colours as `flat` and ignore their alpha (see *Stage 3.5 — celestial rendering*) |
See `SHADERS.md` and `COMPLEMENTARY.md`.

## Stage 3.5 — celestial rendering
| Piece | Responsibility |
|---|---|
| `client.sky.celestial.SkyProfile` / `SkyProfiles` | The data model of a sky and its loader (`assets/*/skies/*.json`, reloaded with resources). |
| `client.sky.celestial.CelestialRenderer` | Draws a profile each frame: dome gradient (day/night/sunset, storm tint), high clouds, star buffer (two twinkle groups, crowded into the galactic band), galactic band strip, nebula billboards, sun glow and core (and sunset flare), bodies as lit camera-facing sphere caps (ground, night lights, clouds, atmosphere shell, rings split behind/in front), aurora curtains. `horizon()` gives the fog colour. |
| `client.sky.celestial.SkyLight` | Stage 7A: lookup textures built in memory (`DynamicTexture`) for the light of bodies; see below. |
| `client.sky.celestial.Meteors` | Shooting stars and showers, deterministic per second of game time (no state). |
| `client.sky.celestial.SkyQuality` | `config/starhaven-client.properties`: high / medium / low. |
| `MoonSky`, `MarsSky`, `OrbitSky` | Now only register dimension effects and route each dimension (and vessel windows / transit) to its profile. |

The celestial sphere turns once a day around the east–west axis; `season_tilt` swings the sun's path north and south
over a 16-day cycle (the Moon's sky uses this for occasional eclipses of the Sun by the Earth).

**Light of bodies (Stage 7A, DECISIONS 90).** No light is carried in vertex colours. Ground and clouds are drawn in one
flat colour; one shade layer over the outermost cap takes its darkness from `SkyLight.SHADE` (u = n·sun, v = the body's
`ambient`), black in space and the dome's colour behind the body by day under an atmosphere (`skyFade`); city lights
are drawn after it on their own mesh of rings of constant n·sun around the anti-sun point, clipped to the visible cap;
the atmosphere shell takes its haze from `SkyLight.HAZE` (n·sun, fresnel) and its back-lit ring from `SkyLight.RIM`
(fresnel), several additive passes when `atmosphere_strength` > 1. Texture coordinates are interpolated per pixel in
every pipeline, so the terminator is smooth whatever the tessellation; shader packs (Complementary's
`gbuffers_skytextured`) declare the vertex colour `flat` and ignore its alpha, which had cut the terminator into a
sawtooth of triangles. The shade layer is drawn with vanilla's `position_tex` shader (colour as the shader colour),
because `position_tex_color` discards alpha under 0.1 and would cut its soft edge into a step.

### Journey sky (Stage 6) ✅
During every timed journey — a shuttle crossing the transit lane, the crew inside a Wayfarer or the Odyssey while it is
`LAUNCHING`/`TRANSIT`/`ARRIVING` — the sky seen through canopies and windows shows the **place left receding behind**
and the **destination approaching ahead**. `OrbitSky.renderVessel` asks `JourneyView.update(partial)`; when a journey
is on it calls `CelestialRenderer.renderJourney("transit", ctx)`, which draws the transit profile's deep-space
background (stars, galactic band, nebulae) in a still, ship-fixed frame and hands the sun and bodies to `JourneySky`.
Normal skies never take this path.

| Piece | Responsibility |
|---|---|
| `JourneyView` | What the client knows, all server-authoritative. Shuttle: synced entity data `STATE_TICKS` (every tick) and `JOURNEY` (`"<place left>\|<crossing ticks>"`, set in `toLane` and when a save resumes mid-crossing), destination from `DESTINATION`, heading = the ship's yaw. Vessel: the `VesselStatus` tag (every second) gains `from`, `to`, `elapsed`, `total`; the client advances `elapsed` on its own clock between updates (no stepping); heading 0 (a vessel's interior cell has its bow to the north). `LAUNCHING` = progress 0, `ARRIVING` = 1. |
| `JourneySky` | Where and how big each body is; draws suns, streaks and bodies (no per-frame allocation; looks cached per place, rebuilt on resource reload). |
| `SkyProfile.Journey` | The `journey` block of `skies/transit.json` (all fields optional). |

**Looks are derived, not hard-coded.** For each place: an orbit uses the body *below* in its own sky (texture, clouds,
night lights, atmosphere, rings, spin, and that sky's azimuth/elevation/size); a surface uses the body of the same name
(`Planet.body()`) wherever another sky shows it, preferring a sky where it is the body below; then an explicit look in
`journey.bodies` (e.g. `asteroid_belt`); then a `px_<body>` texture; finally a cratered disc tinted with
`Planet.colour()`. New worlds appended to `Planets.ALL` with their own sky textures work without code. A place's sun in
space is its own sky's sun (skies with an atmosphere gradient use the transit sun instead of their tinted one).

**Kinds.** *Same body* (surface ↔ its orbit; Halcyon orbit ↔ Viridia, whose orbit sky shows Viridia below): one body
below grows or shrinks between `surface_size` and the orbit sky's size. *Within a planet's system* (Earth ↔ Moon,
moon hops, Halcyon's worlds): both shrink/grow to `far.system`. *Between the Sun's planets*: to `far.planet` (a
bright point) while the Sun stays put (`sun`), its size and colour easing from the origin's sky to the destination's.
*Between stars* (`Planets.interstellar`): planets fade out to `far.star`; the origin star dwindles to a point and moves
behind (to the point opposite the course), the destination star grows from a point ahead (`star.azimuth/elevation`), and the light on
the bodies passes from the star left to `star.light_*` mid-journey (a little wide of the visible star, so the arriving
planet shows a lit face instead of a thin crescent: beauty over realism).

**Sizes and motion.** `size = near · (far/near)^(progress^recede)` for the place left and the mirror image for the
destination (`recede` 0.55: the place left shrinks fast at first, the destination swells mostly near the end, as real
recession does). Below `point_size` a body crossfades to a point of light in its planet colour. Directions follow
parallax along the ship's `course` (Stage 7A, DECISIONS 91; azimuth −20°, elevation +8° relative to the heading): the
place left starts where its own sky showed it (below the ship) and turns along the great circle towards the point
opposite the course by `1 − (sin(size/2)/sin(near/2))²` — its angle from that point shrinks as 1/distance² — so it
slides under the ship and settles behind it, low on the starboard quarter (towards azimuth 160°, −8°); the
destination grows out of the course point and turns towards where its own sky will show it by
`(sin(size/2)/sin(near/2))²`, so a vessel's windows neither jump on arrival nor lose the body early. Before Stage 7 the
place left was blended towards the starboard quarter *above* the horizon (112°→140°, +18°→+12°): from the cockpit it
rose and swung sideways instead of falling away. A
body seen from low above (surface ↔ orbit) is tipped so its visible face shows the latitudes a view from orbit shows,
not its pole (`CelestialRenderer.drawBodyAt(..., tipDeg)`). `streaks`: thin star
streaks racing outward from the course point (strength by kind: 0 within a system, 0.18 between planets, 1 between
stars), faded in and out over the first and last 6 % of the journey (`docs/screenshots/stage6_journey_sky/`,
`docs/screenshots/stage7_sky_fixes/`).

## Stage 4 packages
| Package | Contents |
|---|---|
| `config` | `StarhavenConfig`: `config/starhaven.properties` (server balance, written with defaults, missing keys appended), synced to clients on join (`ModNetwork.Balance`). |
| `data` | `DataVersions` (the `StarhavenDataVersion` field every store writes), `Migrations` (one-time player upgrade), `WorldInfo` (which versions opened the world; downgrade warning). |
| `oxygen` | `OxygenNode` (blocks on a network), `OxygenGrid`/`OxygenGrids` (cached networks over the `oxygen_conductors` tag, like power), `OxygenReservoir` (ships, vehicles, vessels), `OxygenTransfers` (every conserving move), storage tank, distributor, refill station, pipe. |
| `destination` | `WorldShapes` (density functions `world_height`, `europa_shell`, `asteroid_field`), `DestinationSites` (one site kind per place), `DestinationFeatures` (vent fields, geysers, ring debris), vent/geyser/liquid-methane blocks, asteroid drill, methane harvester. |
| `client.destination` | `DestinationSkies` (registers every Stage 4 sky from its profile; haze effects for Venus/Titan), `DestinationEffects` (geyser plumes, injected into the common block through a hook). |
| `client.audio` (Stage 5) | Client-only audio (see `docs/AUDIO.md`): `StarhavenAudio` (one tick in a fixed order, stops on dimension change/death/disconnect, PDA "Audio" button), `AudioSettings` + `AudioSettingsScreen` (group volumes, vacuum filter, music options in `config/starhaven-client.properties`), `AudioMixer` (group volumes, vacuum muffling with an OpenAL EFX low-pass, warning rate limits; via `mixin.client.SoundEngineMixin` and accessors), `BreathingSounds`, `OxygenCues`, `VehicleSounds`, `Ambience`, `MusicDirector` (replaces the music manager in Starhaven places via `MusicManagerMixin`), `LoopSound` (steered loops), `Sfx` (no-repeat takes), `MusicTracks` (generated). Reads only synced state (`ClientState`, entity data); nothing on the server. |

## Stage 5 packages
| Package | Contents |
|---|---|
| `industry` | `EnvironmentGenerator` (one block entity, kinds VENT / GEOTHERMAL / WIND / GEYSER / TIDAL: output from the surroundings, status line says why), `IndustryMachine` (Arc Furnace, Regolith Processor → O₂ producer, Atmospheric Collector, Cryo Condenser on the `ProcessMachine` base), `SurveyScanner` (orbit → the world below's sites as `survey_<dim>_<x>_<z>` discoveries). |
| `capstone` | `DeepSpaceRelay` (Saturn orbit; sets `SpaceData.relayAligned`), `InterstellarNavArray` (teaches `research_interstellar_route`), `Capstones` (nearby players from the level's own player list + their crew). Lengths scale with `capstone.time_percent`. |
| `crew` | `Crews` (SavedData `starhaven_crews`: crews, invitations, founder; pools `research_*`/`survey_*` discoveries on join, completion and login). |
| `survival.Hazards` | Jovian storms (deterministic cycle from game time), Venus pressure by altitude, Enceladus geyser eruptions. |
| `habitat.Elevators` | Elevator Pads: client asks (`ElevatorRide` payload on a jump/sneak edge), the server finds the next pad and checks standing room. |
| `creature`, `client.creature` | Data-driven wildlife (`Species`, `Wildlife`, `AquaticCreature`, `CreatureGoals`, `CreatureSpawning`); see `CREATURES.md`. |
| `halcyon`, `client.halcyon` | The Halcyon system: `HalcyonContent` registration, terrain density functions (`halcyon_height`, `aetheris_islands`), features, plants and crops, `HalcyonSites` (survey-probe wrecks), sky registration. |
| `mixin.PlayerRidingMixin` | Shift does not dismount unless the ship is landed (countdown, launch, journey, maneuvering, set-down). |

### Journeys (Stage 5)
`Planets.transitTicks` gives the standard journey length (same body 20 s, Earth system 1 min, other systems 45 s,
between planets a log-distance curve, Sun↔Halcyon 20 min); `Travel.ticks(from, to, stats)` applies the Ion Drive and
the server's `travel.time_percent`. After the ascent a shuttle and everyone aboard move to the transit lane in
`vessel_interiors` (a far corner per ship, `SkylarkEntity.lanePosition`), state `TRANSIT`; the journey counts only while
someone aboard is online and is saved (`StateTicks`, `TransitFrom`, `Departure`). Arrival searches near the departure
coordinates. Vessels (Wayfarer) pause the same way. Interstellar routes additionally need a Wayfarer with the
Interstellar Drive and a pilot who knows the route (`Travel.routeProblem`).
Stage 6: vessels also save the place they left (`VesselRecord.transitFrom`, key `TransitFrom`, absent in older records
= unknown) and shuttles sync theirs (`SkylarkEntity` `JOURNEY` entity data) for the journey sky (see *Journey sky*).

### Moving a ship on one world (Stage 7K; Stage 5's local flight is retired — DECISIONS 89)
`SkylarkEntity.State` (ordinals saved, append only): LANDED, LAUNCHING, TRANSIT, ARRIVING, FLYING (retired: loads as a
set-down), DESCENDING, COUNTDOWN, MANEUVER. The server moves the ship in every state; `getControllingPassenger()` is
always null. **Ground maneuvering** (`Maneuvering`): G (`ShipCommand` "maneuver"; again: set down) lifts a landed ship into a
1.4-block hover; the pilot's client sends held keys only (`ShipManeuver` payload, every 3 ticks while held) and
`maneuverTick` applies speed, turn, the ground-following height, the 24-block radius round `groundPos`, the cliff /
drop / water / band / collision `Limit`s and the fuel burn; `descendServer` sets it down. Entering or leaving MANEUVER
sends trackers an absolute position (no stale client base). **Local trips** (`LocalTrips`): pad trips to established
surface pads (`Dock.established`, set on the Docking Port's Pad trips page `PadScreen` → `Panels` "establish", checked
by `Docks.establishProblem`) and regions (Navigation's Surface tab), both through the journey lane like a journey
(`tripKind`, `tripTicks`, `Destination.region`); `findSite` picks dry, open ground near a region. **Derelicts**
(`Derelicts`, `KnownWreck` in `SpaceData` "Wrecks", optional data): every 2 s a player in an orbit sights any Stage 7C
wreck within 96 blocks (a barrel with derelict hull above or below it, read from loaded chunks' block entities); a
sighted wreck is a third local trip in that orbit (`Destination.wreck`, `tripKind` 3: pad-trip fuel and time, the ship
keeps station 12–26 blocks from it, `parkSpot`), listed only for players who saw it. Docking into an Odyssey hangar
and leaving it stay journeys (Sol tab); bay to bay inside the hangar is a pad trip. **Launch sequence**:
`beginLaunch` reserves the fuel (`reservedFuel`) and counts down (`COUNTDOWN_TICKS`), G aborts (`abortCountdown`);
then LAUNCHING (hold-down `HOLD_TICKS`, ascent `ASCENT_TICKS`), the lane, ARRIVING (`DESCENT_TICKS`) and touchdown.
`FlightPhase` + `phaseProgress` publish the visible phase for assets; `CameraMixin` shakes the camera from
`shake(partial)` (scaled by Screen Effect Scale and `client.reduced_motion`). Saves: a countdown saves full tanks and
loads landed; LAUNCHING saves `LaunchFuel` and is refunded on load; MANEUVER/FLYING/DESCENDING load as a set-down
(`DataVersions.NO_LOCAL_FLIGHT` = 7).

### Oxygen flow
Sources: `OxygenGeneratorBlockEntity` (water + power, Earth: air + power → its buffer), the Wayfarer's electrolyser
(`Vessels.electrolyse`), Oxygen Candles. Each second an `OxygenGrid` moves generator buffers into storage tanks;
consumers draw on demand (buffers first, then tanks): `OxygenDistributorBlockEntity` → `HabitatManager.addOxygen`
(the only way into habitat air), `OxygenRefillStationBlockEntity` → suit/tanks/shelter packs, `DockingPortBlockEntity`
→ docked ship or vessel, `ChargingPadBlockEntity` → parked vehicle. Breathing (`SurvivalTicker.breathe`, once a second):
habitat air is drawn by `HabitatManager.tick`, vessel air by `Vessels.tick`, cockpit/cab air by the ticker from the
craft (`Breathing.craft`), which also tops the suit up from it; in vacuum the suit and tanks are used. The HUD gets the
current supply in the `Environment` packet.

### Destinations
`Planet` records carry `system`, `au` and `hazards`; `Planets.fuelCost/transitTicks/distanceKm` keep the Stage 1–3
tables for the first six places and compute the rest (climb + log-distance transfer + descent). `Travel.routeProblem`
explains what a route still needs (research, upgrades, range, heat shield). Hazards act in `SurvivalTicker`
(`extremeTemperature`, `destinationHazards`) and `HabitatManager` (insulation doubles breathing on
hot/cold worlds, unplated modules are crushed on Venus and under Europa's ocean). The navigation screen has a second,
solar-system map with reachability and visited markers.

### Vehicles
`SubmersibleEntity` (kind 2) extends `VehicleEntity`: 3D thrust along the pilot's look in water, a rated depth on
Europa, night vision from its lights, sonar pings, air kept for the pilot under water. `VehicleUpgrade.kind` selects
which vehicle an upgrade fits.

## Stage 6: the Odyssey
Package `com.starhaven.odyssey` (common) and `com.starhaven.client.odyssey` (client); workstream O-sys built the
systems, O-art the generated interior (`OdysseyLayout`, `OdysseyInterior`, `OdysseyDecor`) and exterior
(`OdysseyRenderer` + `OdysseyGeometry`); merged (the O-sys stubs are gone).
- **Interior** (O-art): `tools/art/generate_odyssey.py` writes one design as data — `data/starhaven/odyssey/interior.gz`
  (palette of block states + run-length z-slices, 63 × 19 × 120) — and `OdysseyLayout` (anchors, rooms, berths, bays,
  lifts, `roomAt`) from it. `OdysseyInterior.ensure` queues a build that a server-tick handler (registered from
  `OdysseyDecor.init`) runs one z-slice a tick (about 1,200 blocks, loading only that slice's chunks), then calls
  `FITOUT` once and sets `interiorBuilt`; boarding is refused until then. Never rebuilt once built; a build cut short by
  a stop restarts from the bow (same blocks). The protected `odyssey_deck` carries power and oxygen, so each deck is
  one grid; `odyssey_conduit` never bridges the decks.
- **Client** (`OdysseyClient`): the shell renderer and its `STATE` hook, translucent layers for viewport and hangar
  field, the deck-map hook (`OdysseyDecor.openDeckMap` → `DeckMapScreen`, static data), the room-acoustics hook
  (`AudioHooks.ODYSSEY_ROOM` → `OdysseyLayout.roomAt`).
- **Record**: `ShipClass.ODYSSEY` in a `VesselRecord` (`SpaceData`): place, journey state, fuel, battery, air, water,
  upgrades (8 slots), plus Stage 6 fields: roles and names, berth and locker claims, public boarding, journey number
  and participants, bay service set, shuttles away, reactor switch. One record per ship, one cell per ship.
- **Shell**: `OdysseyEntity` (`starhaven:odyssey`) mirrors the record (synced state for the renderer through
  `OdysseyRenderer.STATE`), removes itself when stale, never collides or is pushed. `Odysseys.shellPosition` draws the
  departure burn and arrival glide; there is no shell while crossing.
- **Journeys** (`Odysseys.tick`, from `Vessels.tick`): LANDED (parked) → LAUNCHING (100 ticks) → TRANSIT (advances only
  while someone aboard is online) → ARRIVING (parking point validated by `findParking`: no blocks within 8 of the
  hull, no other parked Odyssey, alternate points in rings of 160 blocks) → LANDED. Fuel charged once in `launch`.
  `check` builds the departure policy; `bayOperation` blocks departure while a shuttle moves in the hangar.
- **Life support and reactor** once a second while anyone is aboard: reactor (2 fuel → 400 E), base 60 E + 20 E per
  person, electrolysis (water + 40 E → 1 O₂, 20/s, never below a tenth of the battery), 1 O₂ per person. Breathing aboard is `Breathing.Air.VESSEL` as
  for the Wayfarer.
- **Taps** (`PowerTapBlockEntity`, `OxygenTapBlockEntity`): the record as a battery node / storage node on the interior
  networks (decision 53). Vehicle charging pads in the cell fall back to the record directly.
- **Bays**: docking ports registered with `Dock.vessel`/`bay` by `OdysseyFitout`; `Odysseys.placeOf` gives their travel
  place; `Travel.options` lists them as "Odyssey *name* · Bay n" (not from inside the same ship, not while it travels,
  not for craft wider than the bay); `Travel.arrive` lands on the bay, another bay of that ship, or the orbit's docks.
  `BayService` moves fuel/air from the record into a docked craft at 10 fuel and 60 O₂ a second when switched on; a
  bay's port skips the ordinary docking-port air refill from its oxygen network (that network is the ship's air), and
  "unload" returns a craft's fuel to the record first.
  `SkylarkEntity` resolves its planet from the carrier while in a hangar, refuses lift-off while the carrier travels,
  keeps maneuvering inside the hangar volume (bays are pad trips), and reports lift-offs/arrivals so the record tracks shuttles away.
- **Construction**: `FlagshipYardBlockEntity` (order, atomic deliveries per `FlagshipYard.STAGES`, build ticks only with
  a player within 64 blocks, commission via `Odysseys.create` beside the yard, drops deliveries if broken).
- **Fit-out**: `OdysseyFitout` (installed as `OdysseyInterior.FITOUT`) places helm, nav table, comms, engineering,
  life-support core, reactor, lab (research station), medical station, the 4 power and 3 oxygen taps, the 12 berth
  plaques and the 3 bay ports at the layout's anchors (an anchor's facing is the block's front) and registers the bays
  (one dock per bay, also if the fit-out runs again after an interrupted build). Hatches, status displays, vehicle
  pads, bunks, lockers and deck maps are part of the interior design itself.
- **Protection and events** (`OdysseyEvents`, `BlockItemPlaceMixin`): building/breaking for crew and up, system blocks
  and bay ports unbreakable in survival, private lockers/berths, transit display on rejoin, berth respawn rule.
- **Screens**: panel kind `odyssey` (`OdysseyPanels`): bridge, people, engineering, life support, yard — one generic
  server-driven `OdysseyScreen` (lines, bars, row buttons, tabs, an input). The Docking Port screen shows bay service.

## Stage 6 packages (the other workstreams)
| Package (common / client) | What | Details |
|---|---|---|
| `galaxy` / `client.galaxy` | Deep-Space Observatory (block entity, surveys as `SurveyTarget`s, `SurveyTargets.register` for later kinds), galaxy map screen, `galaxy_request`/`galaxy_info` payloads | `STAGE6_GALAXY.md` |
| `propulsion` | `Propulsion` (phases, cruise engine per leg, departure charges), `RoutePlan` + `PlanNet`, engine page | `STAGE6_PROPULSION.md` |
| `elysian`, `obsidian`, `nyx` / `client.elysian`, `client.nyx`, `client.creature.*` | one package per star system: places (appended to `Planets.ALL`), terrain density functions, Java growth/site features, blocks, items, machines, species on the shared creature architecture, research, hazards | `STAGE6_ELYSIAN.md`, `STAGE6_OBSIDIAN.md`, `STAGE6_NYX.md` |
| `deepspace` | `DeepSpacePlaces` (orbit places hidden until surveyed), `Designs` + `SitePlan` (whole-site plans placed chunk by chunk by `DeepSpaceSites`), `Hazards`, `Anomalies`, `TidalZone`, Nebula Gas Collector, Horizon Array | `STAGE6_DEEPSPACE.md` |
| `infra` | Fusion Reactor, hubs (`Hubs`, `InfraData` SavedData, versioned), science projects (`Projects`, `ProjectConsole`) | `STAGE6_INFRA.md` |
| `client.sky` (journey sky) | `JourneyView`: during any timed journey the sky draws the place left and the destination from `VesselStatus`/transit progress | "Journey sky" above |

Every system hooks into shared code through small marked edits ("Stage 6E/F/G/H/I" comments): `Planets.ALL`,
`Research` (appended, ordinals kept), `FabricatorRecipes`, `Discoveries`, `CreatureSpecies.ALL_WORLDS`, `WorldOres`
(`tools/data/vanilla_ores.py`), the music director's pools and the sky profiles.

## Release checks (Stage 6J)
- `ProgressionGameTests.everySurvivalItemIsObtainable`: a fixpoint over the real game data (see DECISIONS 68); writes
  `build/gametest/progression-report.txt` (the order things become obtainable, and why anything is not).
- `ProgressionGameTests.registryIdsAreListed`: every Starhaven registry id to `build/gametest/registry-ids.txt`;
  `tools/check/check_ids.py` compares it with older release JARs (no id may disappear).
- `ConservationGameTests`: storage blocks keep exactly what they held when broken and placed again.
- `MigrationCheck` (`-Dstarhaven.selftest=migr6` on a copy of an older world): history, old vessels/docks/research,
  every new dimension generating on first use, routes listing the new stars once known, deep space hidden.
- `tools/check/world_summary.py`: reads a world's Starhaven data (history, vessels and reserves, docks, players) for
  before/after comparisons of migrations; never writes.

## Single authoritative state
- **Player progress**: one `PlayerData` attachment on the player (persistent, copied on death, synced to its owner).
- **Shuttle**: exactly one `SkylarkEntity`. Travelling creates the copy in the destination dimension and discards the
  original in the same tick; cockpit menus are closed first so no container can duplicate items. A save during flight
  reloads as a landing.
- **Habitats**: one `HabitatManager` SavedData per dimension; hull blocks are unbreakable and drop nothing, so the
  materials exist either as items or as a registered module, never both.
- **Machines**: block entities; they only tick in loaded chunks (no offline production, no chunk loading).
- **Vehicles**: one rover/exosuit entity, or one packed crate carrying its NBT, never both.
- **Mars weather and waypoints**: one SavedData each (weather on the Mars level, waypoints world-wide).
- **Stations/docks/vessels**: one `SpaceData` record each; docks and stations are re-derived from blocks where they
  exist (a port re-registers itself if its record is missing).

## Flight
The cockpit's Launch button sends `Launch(shipId, planet)`; the server validates (seated, fuel, clear sky) and starts
the automatic sequence. At the end of the ascent the shuttle (and seated pilot) move to the destination level, wait out
the transit (client overlay), then descend 90 blocks to a landing site: the remembered pad on that planet if it is
still clear, else the flattest dry 5×5 spot near the same x/z.

## Rendering
The shuttle model is generated by `tools/art/generate_ship_textures.py` (texture atlas + `ShipGeometry.java`). Block and
item textures come from `tools/art/generate_textures.py`. The Moon sky is drawn by `MoonSky` (stars, sun following the
day, Earth fixed in the sky); `DimensionSpecialEffects` disables clouds and weather.
