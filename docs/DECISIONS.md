# Decisions

1. **Restart as a standalone mod (Starhaven).** The Ad Astra addon (Starbound Frontier) is archived (branch
   `archive/starbound-frontier`, tag `starbound-frontier-final`, bundle in `/home/user/project-archives/`). A
   self-contained mod keeps the feel, balance and UI under our control and needs only Fabric API.
2. **Fabric 1.21.1 + Mojang mappings/Parchment**, Loom 1.13. Stable target with mature Fabric API (attachments with
   sync, data-driven dimensions).
3. **Oxygen lives in the suit (player attachment) and in tank items**, drained suit-first. No extra slots or keybinds:
   tanks just sit in the inventory.
4. **Breathable spaces are logical habitat modules**, not flood-filled air. Prefab modules with ports make sealing
   reliable, cheap to compute and easy to explain ("pressurised / breach / airlock open").
5. **Hull blocks are unbreakable, built and removed only by the Habitat Builder with a full refund.** No griefable
   seals, no duplication, no mystery leaks. A hull destroyed by other means (explosions, commands) marks a breach that
   the builder repairs.
6. **Power is a contact grid** (machines, batteries, cables and habitat hulls conduct). No voltage tiers, no
   per-cable throughput, numbers shown on every power block.
7. **One shuttle class, automatic flight.** No manual piloting or orbital mechanics (brief exclusions). Travel is a
   short, skippable-feeling sequence; fuel is the only resource that gates it.
8. **Moon gravity via vanilla attributes** (`gravity`, `fall_damage_multiplier`) — no mixins needed.
9. **Fabricator recipes are code-defined** so the screen can show categories, descriptions and unlock conditions.
   The Fabricator itself is a normal crafting-table recipe.
10. **No mixins in Stage 1.** Everything uses Fabric API events and vanilla extension points.
11. **Programmatic UI theme** (white frame, navy displays, teal/orange accents) instead of GUI textures: consistent and
    resolution-independent.
12. **Tests run the real game**: GameTests for units, a dedicated-server self-test for the whole loop plus a restart,
    and a real client under Xvfb for screenshots.

## Stage 2
13. **Orbits are void dimensions** (`earth_orbit`, `lunar_orbit`) with a custom sky that shows the planet below. Each
    station gets its own spot 2,048 blocks apart; nothing is force-loaded.
14. **A station starts as a kit, not a building.** The kit unfolds into a deck and one docking port; everything else is
    built by the player with the same Habitat Builder as on the Moon (no ground needed in orbit).
15. **Docking ports are the arrival points** for every spacecraft and the place where fuel and charging happen. Fuel
    tanks connect by proximity (8 blocks), not by pipes, to keep it simple.
16. **The Wayfarer is a record + shell + interior cell.** Moving block structures or copying interiors would risk
    duplication and heavy world edits; a fixed interior in its own dimension plus an authoritative record lets the
    vessel fly while you walk inside and keeps exactly one vessel.
17. **Upgrades and big ships need a Shipyard Console at a dock**, and the Wayfarer can only be assembled in orbit —
    that gives stations a purpose. Minor repairs (Repair Kit) work anywhere.
18. **Research consumes found samples** (data cores from sites, anorthosite, photonic crystals): no points, no long
    timers (10 s analysis). Sites are placed from the seed so the telescope can find them without a registry.
19. **Spacewalks use flight controls** (jump up, sneak down) at slow speed; a suit tether pulls drifters back. This
    avoids the frustration of real zero-g physics.
20. **Hazards stay light**: crater cold doubles suit oxygen use (Thermal Lining removes it), orbital radiation builds a
    dose shown on the HUD (shielding reduces it, it fades indoors). No new status bars unless relevant.
21. **Music uses biome music** in our dimensions (continuous, vanilla Music volume slider) plus a transit track; all
    audio is synthesized for this project (tools/audio).
22. **Built JARs are committed** to `release/` (user request).

## 23. Cockpits are real geometry, checked by the generator (Stage 3A)
The first-person cockpit bug came from a seat placed by hand inside a solid nose box. Seats are now generated from the
model geometry and every seated vehicle must pass `check_cockpit` (eye clearance, head clearance, forward and side view
cones through glass only) or the model is not written. Glass is its own model group drawn translucent. We did not
force third person or hide the hull: the player sits in a cabin and looks out.

## 24. Fall damage follows gravity
Safe fall distance = 3 / g (the impact speed of a 3-block Earth fall), damage multiplier = g. Low gravity makes high
jumps safe but long falls still hurt.

## 25. Mars is one seeded dimension with six regions from climate noise (Stage 3)
Terrain is a custom density function (`MarsTerrain`) with a custom biome source that reads the same climate values,
so a region's shape and its look always agree (canyon floors are where the canyon noise says, not where a biome
happens to land). Shares were tuned from sampled worlds: plains ~42 %, highlands ~25 %, polar, volcanic, dust basin
and canyons 7–9 % each, so a player meets three or more regions within ~600 blocks.

## 26. Vehicles are driven by hand; spacecraft are not
The brief allows manual driving on the ground. Rover and exosuit use boat-style client-authoritative movement (the
server only checks energy, from the position change). Spacecraft keep automatic launch/landing (exclusion: no manual
piloting, no seamless atmospheric entry).

## 27. Vehicles keep one authoritative copy
Packing a vehicle at a Garage Console turns the entity into a crate item carrying its whole NBT (battery, cargo,
upgrades, name) and discards the entity; unpacking spawns it again from that data. At no time do an entity and a
crate both exist. Recover (vehicle screen button) moves the same entity to the nearest free spot (up to 12 blocks up,
6 around) for a tenth of its battery; it never copies it.

## 28. Charging and machines draw from the grid; there is no free energy
Charging pads, the water extractor, the atmospheric processor and research all pull from the contact grid. The fuel
cell burns fuel canisters (6,000 E each) and only runs while the grid needs power, so fuel is never wasted silently.

## 29. Dust storms are rare, announced and survivable
Calm phases last 25–45 minutes (the first one 10 minutes after the first visit), a 90 s warning precedes every storm,
storms last 4–6 minutes. They cut solar output to 20 %, raise oxygen use by half outdoors, slow rovers and hide the
sky; inside a habitat, a vehicle, a shelter or a ship nothing changes. Weather pauses while nobody is on Mars.

## 30. Mars needs a Heat Shield and research, and tells you about the way home
Landing on Mars requires Deep-Space Navigation and a Heat Shield upgrade (orbit does not). Navigation always shows the
cost of the return trip, and Mars can make fuel (atmospheric processor), so a stranded player has a way back besides
the Emergency Recovery Beacon.

## 31. The Vehicle Bay habitat module was dropped from Stage 3
The garage is a Garage Console plus Vehicle Charging Pads you place anywhere (indoors or out). A dedicated open-fronted
module added building rules (unpressurised module inside a pressurised habitat) without adding play. Not registered.

## 32. Skies are data: one JSON profile per destination (Stage 3.5)
`assets/<ns>/skies/<name>.json` describes a sky: atmosphere gradient and high clouds, stars, galactic band, nebulae,
sun, bodies (planets and moons with clouds, night lights, atmospheres and rings; anchored to the ground, the turning
sky, their own orbit, or below a station), meteors, auroras, a storm tint. `CelestialRenderer` draws any profile, so
a new planet needs a JSON file and textures, not code, and a resource pack can restyle a sky (F3+T reloads).
Beauty beats astronomy: moons are drawn larger than life, Mars orbit shows a distant ringed giant.

## 33. Planets are lit spheres, built facing the camera
Each body is the camera-facing cap of a sphere whose vertex rings run parallel to its silhouette, so the limb stays
round at any size (a planet below a station spans over 100°). Lighting from the sun direction gives day and night
sides, a soft terminator, phases and eclipses for free; night lights, a faster cloud layer and an atmosphere shell
(fresnel limb glow, a red ring when back-lit) are extra passes. Celestial textures are high resolution (up to
2048×1024) and linearly filtered: an explicit exception to the 16×16 block-art rule, made by
`tools/art/generate_sky_textures.py`.

## 34. Sky quality is a client setting, not a requirement
`config/starhaven-client.properties` → `sky_quality=high|medium|low` trades star count, sphere detail, clouds,
nebulae, meteors and auroras. Stars live in a static GPU buffer; per-frame geometry reuses scratch objects. No shader
pack is needed; Sodium works (tested); Iris works in a production client without a shader pack (tested; see TESTING.md).
## 35. Habitat looks are hull variants chosen by position, not by neighbours
Stage 3.5 makes modules look like homes (rounded edges, ribs, collars, framed windows, a real dome) without new
items or gameplay rules. The builder still places one cell type per position; `ModuleLayout.style` picks a variant block
and state for it deterministically, so every module of a type looks the same, previews and integrity stay simple, and
the blocks never change on neighbour updates (players can build against a habitat as before; every variant collides
as a full cube). Old worlds keep their Stage 1 blocks until the builder re-places a module, which restyles it; breach
detection was already event based, so both generations count as hull. Support struts are part of the base block's
model, shown where the ground is missing, rather than extra blocks, so refunds and overlap checks are unchanged.
Rounded blocks are `noOcclusion` (neighbours keep their faces behind the curves) but still block light fully, so
interiors stay dark at night and are lit by their own lamps. Protruding parts draw their side faces with the light of
the neighbouring wall block (vanilla samples the face's neighbour for full-collision blocks), so they look shadowed;
they are dark graphite, where that reads as depth.

## 36. Oxygen is conserved: one unit, moved never created (Stage 4)
Everything counts O₂ units (one second of breathing for one person): suits, tanks, shelter packs, habitat air, ship,
vessel and vehicle reservoirs, storage tanks, generator buffers. Only machines that consume something create it — the
Oxygen Generator (water + power; on Earth, compressed air + power) and the Wayfarer's onboard electrolyser — and the
Oxygen Candle (a crafted, one-use chemical source). Every other path is a transfer: take from one store, put into
another, return what did not fit (`oxygen/OxygenTransfers`). Breathable rooms and cockpits no longer refill suits; a
craft tops the suit up from *its own* reservoir. A planet's own air (Earth) is breathable but fills nothing. The
GameTests check conservation for each transfer.

## 37. Oxygen networks reuse the power-grid model
Oxygen blocks join by touching, through oxygen pipes, or through habitat hull (so a base is one network without
plumbing, like its power). Grids are cached and rebuilt lazily with a bounded flood fill when any conductor changes
(the same invalidation as power), and they move oxygen once a second. There is no fluid simulation, no pressure
solver and no per-tick flood fill of rooms: habitat air stays per-module numbers with capacity by module volume, and
only a Distributor can raise them — so "a sealed room alone isn't breathable" falls out of the model.

## 38. Data versions and one-time migrations
Every Starhaven store writes `StarhavenDataVersion` (`data/DataVersions`); reading an older version converts once and
logs `[migrate] …`. Version 4 (Stage 4) converts tick-based oxygen to units in proportion, gives pre-existing craft half
a reservoir and players at least half a suit, once (the version field makes it non-repeatable). `WorldInfo` records
which Starhaven versions opened a world and refuses to lower it, warning loudly when a newer world meets an older mod.
Registry ids are never renamed: the old `starhaven:oxygen` component stays registered only to read old items.

## 39. Server-authoritative balance, synced to clients
`config/starhaven.properties` (server) holds the oxygen balance (suit tiers 5/10/20 min, tanks, rover 30, exosuit 20,
sub 40, Skylark 60, Kestrel 120, Wayfarer 180 min, generator and refill rates, storage sizes). The server sends the
values on join so HUDs and tooltips agree with the rules that actually run.

## 40. Destinations are data plus one height function each
Stage 4 adds eight places without new render code: each is a dimension + noise settings + biomes (written by
`tools/data/generate_stage4_worlds.py`), a sky profile, and a `shape` of the shared `starhaven:world_height` density
function (Mercury, Venus, Europa, Titan, Enceladus) or a special one (`europa_shell` for the ice over the ocean,
`asteroid_field` for the belt). Thick liquids are cheap: Venus uses vanilla lava as its sea, Titan a static
`liquid_methane` block as its default fluid (no flowing-fluid code), Europa ordinary water under the ice.

## 41. Routes need equipment, not grind
Interplanetary travel is gated by research (Deep-Space Navigation) and ship upgrades that each mean something —
Thermal Shielding near the Sun, Pressure Hull for Venus, Radiation Shielding for Jupiter's belts, the Deep-Space
Drive for the giants — plus fuel range, which staging through orbits solves. Three upgrade slots force choices per
journey. Fuel follows a gentle log-distance curve so the outer planets are reachable, not impossible; transit stays
under 30 seconds. The Stage 1–3 fuel table is kept exactly for the original six places.

## 42. One abandoned site per destination, always near the origin
Each destination has one site kind with a terminal holding that place's research sample, one per 320-block cell
(orbits: 512) and always one 100–160 blocks from the origin, so research never depends on luck or long searches.
Generated by one feature that reads the dimension, built from existing hull/debris blocks plus each world's own.

## 43. The submersible is a vehicle, the ocean is plain water
The Selkie Submersible reuses everything vehicles already have (battery, cab air, cargo, three upgrade slots, garage,
packing, charging pads) and adds 3D movement and a depth rating. Underwater habitats are ordinary modules (the builder
clears water inside) with Pressure Plating; the airlock pumps flood water out when it cycles. No new fluid, no custom
pressure simulation.

## 44. Terrain heights are cached per column, per thread
Starhaven's terrain is a column height turned into solid/air per block (`mars_solid`, `europa_shell`). Minecraft
samples the final density block by block, and `cache_2d` remembers only the last column, so the height function
(four noises plus crater/volcano layouts) ran for nearly every block. Measured on a production server, that made Mars
16× and Mercury 10× slower to generate than the vanilla Overworld. Each height function now keeps a direct-mapped
cache of 1,024 recent columns per worker thread (`WorldShapes.ColumnCache`). The height is a pure function of
(x, z), so the terrain is bit-for-bit the same and old Mars chunks meet new ones without seams. Layout salts come
from one world constant instead of a noise per crater cell. Result: 10–57 ms per chunk everywhere (vanilla ≈ 50).

## 45. Journeys take time and pass through a lane, not a loading screen (Stage 5)
Travel stays destination-based (no manual interplanetary piloting), but it now takes time that follows distance:
20 s to orbit, 1 min to the Moon, about 3 min to Mars, 8–12 min to the outer planets, 20 min to Halcyon. During the
crossing the ship and everyone aboard are moved to a far corner of `vessel_interiors` (the transit lane), so a shuttle
is a real place you sit in and a Wayfarer is a real interior you walk around in. The journey advances only while
someone aboard is online (no unloaded travel), it is saved, and arrival sites are searched near the departure
coordinates, never near the lane. Better engines shorten it (Ion Drive −45 %). The server's `travel.time_percent`
scales everything (self-tests use 20 %).

## 46. Local flight is arcade and stays inside one dimension
The brief allowed manual flight within a dimension: lift off (G), fly with the mouse and WASD, land (L) — or auto-land
on a free pad you are allowed to use within 48 blocks. It is client-driven like boats (smooth for the pilot) with fuel
charged on the server, and no flight is saved: a ship found flying at load settles where it is. Climbing out of the
world is capped, so it can never become a way to leave a planet.

## 47. Pads have owners, crews are a small explicit group
Pads record who placed them and an access level (public / crew / private). Crews are created and joined from the PDA,
share research and survey finds, and nothing else: no ranks, no shared inventories, no remote control. Pads placed
before Stage 5 have no owner and stay public until someone claims them by changing their access.

## 48. Capstones gate the first other star; the jump needs a vessel, a drive and knowledge
Halcyon is reached through two capstone projects (a Deep-Space Relay aligned in Saturn orbit, then an Interstellar
Navigation Array charting the route) and a Wayfarer with an Interstellar Drive. The relay is a server-wide fact (set
once, never undone); the route is per-player knowledge, shared with the crew like research. Both projects are
machines that only work while loaded and powered — no unloaded progress. `capstone.time_percent` scales them for tests.

## 49. The Recovery Beacon is retired by conversion, not removal
The beacon teleported you home, which undercut oxygen, fuel and distance. Its id stays registered; it is hidden from
the creative tab and has no recipe, and using one salvages it into its parts (4 iron, 2 redstone, 1 ender pearl).
Nothing in a player's inventory disappears.

## 50. A habitat is breathable from 30 % air, and says so honestly
A freshly sealed room is no longer breathable at a few percent. The HUD names the state — no oxygen, pressurising,
thin air, breach, venting, airlock open — and a habitat counts as breathable from 30 % (`oxygen.habitat.breathable_percent`).
A guided first-habitat chain of hints and advancements walks new players through power → water → generator →
storage → distributor → refill → reserve.

## 51. Ship hangars are not in Stage 5
A pressurised hangar a ship can fly into needs a large open-fronted module, a door that seals, and a reliable
auto-landing path into an enclosed space; none of that is solid enough yet. Vehicles keep the Garage Console; ships
land on pads (now with "bring it onto the pad"). Recorded as remaining work in NEXT_STEPS.

## 52. The Odyssey is a vessel record with its own journey code, not a bigger Wayfarer
`ShipClass.ODYSSEY` (appended) reuses the Wayfarer's architecture — one `VesselRecord` is the only authority, the
outside is a shell that mirrors it (`OdysseyEntity`), the inside is its own cell of `vessel_interiors` — but its
journeys, life support and reactor live in `odyssey.Odysseys` (called from `Vessels.tick`) because it never lands:
it travels orbit to orbit, parks at a validated free point (no pad, no landing site, never on a structure), has no
shell at all while crossing, and checks the people and shuttles of the ship before departing. New record fields are
written for Odysseys only and default safely when absent, so a Stage 5 Wayfarer record round-trips byte-identical
and no data version bump or migration was needed (GameTest `odysseyRecordRoundTrip`).

## 53. Ship taps make the record a battery and a tank on ordinary networks
Instead of special "ship-powered" machines, a Ship Power Tap is a battery node on the interior power grid whose store
is the record's energy, and a Ship Oxygen Tap is a storage node on the interior oxygen network whose store is the
record's air, each with a per-tick / per-second rate. The existing grid logic then does the rest: machines draw
generation first and then batteries (the ship), surplus charges batteries (the ship), generators push into tanks (the
ship), refill stations draw from tanks (the ship). Every unit is a take matched by a put; nothing is made.

## 54. Hangar bays are ordinary docks whose place is their ship's place
A bay is a Docking Port inside the cell, registered with `Dock.vessel`/`Dock.bay`. `Odysseys.placeOf` resolves its
place for travel from the record (null while the ship travels), so navigation lists "Odyssey *name* · Bay n" wherever
the ship is parked, and the existing assisted arrival descends onto the pad through the open hangar field. A busy bay
diverts to the same ship's next free bay; a ship that has left diverts to the orbit's ordinary docks. Shuttles in a
bay simply travel with the cell. Bay service moves fuel and air from the record at a fixed rate, only when switched
on. This replaces decision 51 for the Odyssey (station hangars remain unbuilt).

## 55. Departure policy: tell, confirm, never move people
The bridge's departure check lists everyone with a role who is not aboard (and where), shuttles that left a bay and
have not returned, and craft in the hangar. If anyone or anything is away, departing needs an explicit second button.
Absent people are messaged, never teleported. Journeys advance only while someone aboard is online and persist through
restarts with the fuel charged once at departure (self-test phases 8/8b).

## 56. Roles are per ship and tiny
Owner, captain, pilot, crew, guest, stored in the record. Flying: owner/captain/pilot; building and breaking inside
the cell: crew and up (a `BlockItem.place` mixin and the break event); system blocks: nobody in survival (unbreakable
properties plus the break event for bay ports); managing people: captains (only the owner names captains). A Stage 5
crew can be given the crew role in one click; there are no factions and no shared inventories. Berths and lockers
are claims in the record; a berth respawn is honoured only while life support is online.

## 57. The interior and the shell renderer are a contract with O-art
O-sys ships stubs of `OdysseyLayout` (anchors), `OdysseyInterior` (`ensure`, `buildAt`, `FITOUT`) and
`client.odyssey.OdysseyRenderer` (constructor + `STATE` hook) with the exact contract API; every system finds its
blocks only through the layout's anchors and `OdysseyFitout` fills them, so O-art's generated files replace the stubs
at the merge without code changes.

## 58. Journeys have a phase and a cruise; interplanetary time follows the distance shown (Stage 6D propulsion)
A journey is a climb-out/approach (*phase*) plus a deep-space *cruise*; each part runs on the best installed engine
that works there, and engines never multiply. Between planets the standard time is 40 s + 200 s × Δau^0.55 instead of
Stage 5's log of the distance ratio, which made Mars → Mercury (169 M km) longer than Mars → Jupiter (550 M km). Mars
(3 min) and Jupiter (8 min) are kept; Saturn 11 m 29 s (was 10 m 27 s), Mercury from Earth 3 m 12 s (was 5 m 8 s).
Hops inside a planetary system stay fixed short hops (20 s, Earth ↔ Moon 60 s, 45 s), stars unchanged. Fuel is
unchanged. Saved journeys keep their stored transit ticks, so nothing in flight changes. Checked per origin for every
engine set (GameTest `durationsGrowWithDistance`).

## 59. No engine module changes its effect; new engines are new ids
The Efficient Engine, Deep-Space Drive, Ion Drive and Interstellar Drive keep exactly their Stage 2–5 effects on every
class (GameTest over every class × module set × route). The Ion Drive therefore stays a fast engine with no running
cost; the trade-offs live in the new modules: the **Fusion Drive** (`upgrade_fusion_drive`; Wayfarer, Condor, Odyssey)
is the fastest cruise between planets but is never lit inside a system, burns ignition fuel and takes a containment
charge from the battery (the Condor, without a battery, pays it as fuel); the **Fold Drive Mk II**
(`upgrade_fold_drive`, vessels) is the fastest and most frugal crossing between stars for a fold charge per light year.
Both are appended to `Upgrade`; no id was renamed, no data version changed (nothing saved changes meaning).

## 60. Drive charges are taken at departure, like fuel
The fusion containment and the fold charge leave the battery once, when the journey starts, and a vessel without the
charge (plus, for the Wayfarer, the crossing's life support) is refused with the amount and the ways to get it. This
keeps journeys a single server-side transaction (no half-charged states to resume after a restart) and the numbers
checkable (GameTest `driveChargeLeavesTheBatteryConserved`). Energy only ever comes from the battery, which docks,
generators and the reactor fill from fuel or power.

## 61. Route plans are advisory and per player
The galaxy map's planning mode is the same map in another mode, opened from the ship's Navigation or the Odyssey's
bridge (no second navigation UI). A plan is up to five stops held per player while the server runs (a screen
selection, not saved); every figure is computed on the server with the ship's real engines and the pilot's knowledge.
"Go" selects a destination in Navigation (plots it on the bridge); the pilot launches every leg. No automation.

## 62. Every seat is generated and checked with a whole seated body; the Kestrel grows inside its pad (0.5.1)
*(Numbered 52 on the `hotfix/0.5.1` branch, which split off before decisions 52–61 were written; on the main line
it is 62, and this file is the one consistent sequence 1–71.)*
A player reported the Kestrel's passenger sitting in the wall. The Kestrel's model had a one-seat cockpit and
`SkylarkEntity` put passenger 1 a fixed 1.1 blocks behind the pilot: inside the fuselage and the fairing behind the
bulkhead. Seats are now data for every passenger, as they already were for the Condor: the ship generator writes
`CockpitSeats.KESTREL_SEATS` / `CONDOR_SEATS` and the entity only reads them. `check_occupants` (next to
`check_cockpit`) models the seated player the way the client draws it (15/16 scale, feet 0.6 below the seat, riding
pose: legs 81° forward and splayed, arms 36° forward with the idle sway) and refuses a ship where any occupant's head,
torso, arms or legs enter hull or glass other than that occupant's own seat, where two occupants overlap, or where a
passenger cannot see out. Seated bodies are held facing the nose (only the head turns), because a body swinging
after the head would sweep the legs through the walls.

The Kestrel was rebuilt bigger *within* its 4 × 7 pad footprint (`ShipClass.KESTREL` unchanged): until 0.5.0 the
model used 3.75 × 6.5 blocks and its nose overhung the pad by 5 texels; now it fills 4.0 × 6.9 blocks exactly (x ±32,
z −56..55) and stands 2.94 blocks tall (was 2.69), under the pads' 3-block clearance. Its cabin grew from 22 to 26
texels wide and from 28 to 48 long, a tandem two-seater (pilot ahead, passenger 21 texels behind on a 3-texel step so
the passenger sees past the pilot's headrest). Growing the footprint was rejected: `padClear` tests the footprint
box, so a larger Kestrel would stop fitting pads (and Odyssey bays) that take it today. The check also found the
Condor's rear row of three passengers elbow to elbow inside each other and the outer two in the cabin walls: its five
passenger seats are now three rows of 2 + 2 + 1 (one row per window span; still five seats). The pilots' side
consoles were lowered so a resting hand stays above them. Seat positions are computed live, so existing ships and
worlds need no migration. Cockpit glass no longer writes depth (`ShipGlassRenderType`): drawn with vanilla's
translucent entity type, it hid any occupant the client happened to draw after the ship. The planetary vehicles'
drivers are checked report-only for now (they graze their consoles by up to 2.3 texels): follow-up work.

## 63. The Fusion Reactor follows the load and stores nothing (Stage 6I infrastructure)
A fusion plant that ran flat out would either waste pellets (surplus with nowhere to go is lost in a full grid) or
need its own storage. Instead it makes, each tick, what the grid used last tick plus the room left in its batteries,
less the other generators and less this tick's output still waiting in the pool, up to 800 E/t. Every E it makes is
taken out of a pellet at the moment it enters the grid (`FusionReactor.generate`), so made = pellet energy used, and
with batteries on the grid made = stored + used (GameTest: 120,000 E made, 120,000 E stored, 0 lost; dedicated-server
check: reactor output = ship + banks within one tick). Storage stays with the existing Battery Banks and Storm
Capacitors. Cooling is a placement rule (2 of 6 faces against water or any world's ice), not a mini-game; without
coolant or fuel it shuts down and says why. It never explodes and has no wear. Fuel comes from existing resources:
deuterium from ice (Moon, Mars, belt, Saturn's rings) and helium-3 from lunar ilmenite; Glacius cryo crystals make a
denser pellet. Gated by Thermal Engineering (Infernum) and built from Ferrus, Glacius, Infernum and Sol materials.

## 64. A hub is a station with a mooring, not a transport system
The Hub Console registers one hub per station (`starhaven_infra`, versioned) with a mooring 40 blocks out from its
front. An Odyssey arriving in that orbit moors there instead of its own lane when its owner may use the hub (open by
default, crew-only on request) and the mooring is clear — the only change to the journey code is the preferred point
(`Odysseys.arrive`), and the hop to the mooring from inside the same orbit is a local, single-dimension move for 25 fuel.
Service of the moored ship moves fuel, air and power from the station's own tanks and grid at fixed rates, only while
the station is loaded and only when the ship's crew switches it on. Nothing travels by itself: no cargo routes, no
remote inventories, no "hub network". Hubs show on the bridge and in the route planner from the register's
"as last seen" figures, like docks' fuel depots.

## 65. Science projects are knowledge, built where they belong
Each of the four projects is tied to one existing world (Jupiter orbit, Mercury, Europa, Titan) chosen to give a
weak destination a lasting purpose, takes only existing materials from many worlds (no new intermediate components),
three co-operative delivery stages (items leave the inventory when counted, drop back if the console is broken or the
project abandoned before its run), then a long powered run that advances only while loaded (`capstone.time_percent`
scales it). The reward is a `research_` id: crews share it, everyone near at completion learns it, visitors later too.
Rewards are modest and concrete: observatory surveys ×2, survey scanners ×2 and 40 finds, a medical blueprint (Gene-
Therapy Kit), a ship-upgrade blueprint (Fuel Recycler, −15 % journey fuel; appended to `Upgrade`). No project is
required for anything.

## 66. Flagship customisation stays small
The owner can rename the Odyssey from its People page (the record's name; the shell, panels and bays follow). Berth
colour variants, a name-plate block and hangar lighting variants were not added: the existing O-art decor already
covers the berths' looks, and a text-rendering name plate would need a new block-entity renderer for little gain.

## 67. Deep-space places are orbits that stay hidden until surveyed
The derelicts, Threshold Station, the Ember Nebula and Erebus are orbit places in `Planets.ALL` (zero g, vacuum, the
tether, an Odyssey berth or an outpost station), not a new kind of destination: travel, the galaxy map, journeys and the
propulsion figures all work unchanged. What is new is only visibility: a place is listed once the player (or crew) knows
its observatory survey result or has been there. Discovery is a chain of surveys calibrated by what the previous site
held (flight recorder, station archive, nebular gas) and one decoded signal: no luck, no circularity. Sites are hand
designs built as whole plans and placed chunk by chunk, so ships can be 70-100 blocks long; they count as tether
anchors. Hazards are blocks with a stated radius and a warning ring wider than it; the black hole's danger is a marked
wall in space (x 320) with a warning band before it. The lensing of Erebus is a texture (a camera-facing halo) and an
emissive ring, two small data fields in the sky profile, not a simulation.

## 68. Release audits are tests, not lists (Stage 6J)
Progression and conservation were audited by GameTests rather than by reading recipes: `ProgressionGameTests` builds a
fixpoint over the real game data (vanilla survival as the start, the travel rules of `Travel.routeProblem`, world blocks
from the dimensions' own generators and features, drops with real tools, loot tables rolled, vanilla and Fabricator
recipes, research, scanner discoveries, shipyard, Flagship Yard, capstones, observatory surveys, projects, machine
products) and fails on any survival item without a source and on any circular step (the Odyssey and every new star's
route must come from Sol and Halcyon alone). Blocks that only Java features place are listed with their world-check
evidence. The id contract is generated from the registries (`registryIdsAreListed` + `tools/check/check_ids.py`, which
also proves no id of 0.1.0 … 0.5.1 disappeared). A hand list would drift; a test does not.

## 69. Natural fixtures are not survival items
Hydrothermal vents, geyser vents and Ferrus lodes keep their block items (creative building, old ids) but mining one
yields its rock or ore, never the fixture: the machines that need them (Vent Generator, Geyser Tap, Deep Drill) must be
built where the world provides them. Carrying a vent home would undo each world's reason to build there
(`PLANETARY_PURPOSES.md`). The Odyssey's protected structure blocks are likewise creative-only.

## 70. Richer, not unlimited: Infernum's diamonds stay inside the world-ore rarity guard
The release ore check (`runOreCheck`, every world generated for real) found Infernum's diamond ore at 16.6 blocks per
chunk, beyond the guard of 12 per chunk that keeps diamonds and emeralds rare on every Starhaven world. Infernum keeps
its purpose as the richest diamond world (8.4 per chunk after the fix, Umbra 6.2, the asteroid belt 0.9, vanilla about
4) with 3 vein attempts a chunk instead of 6. Infernum is new in 0.6.0, so no existing world has the old density.

## 71. Every dimension has its own shader profile
The 0.6.0 shader ZIP was packed before the Elysian, Obsidian, Nyx and deep-space places were merged, so those 17
dimensions fell back to the Overworld profile (Overworld haze and light in vacuum). The packager's lint (every Starhaven
dimension mapped) caught it at the release; each place now has a profile following its sky (vacuum places share the
light of their star: Elysian, Obsidian, Nyx/Erebus, the far Sun, Halcyon). The pack stays optional (`SHADERS.md`).

## 72. Breathing is removed, its sound ids stay (Stage 7A)
Players asked for the recurring helmet breathing to go completely. The client manager (`BreathingSounds`) is deleted,
but registry ids are permanent: `breath.inhale`, `breath.exhale`, `breath.inhale_heavy`, `breath.exhale_heavy` and
`breath.gasp` stay registered and defined, all pointing at one 50 ms silent file (24 takes, 344 KB, deleted), without
subtitles. Two guards keep them silent whatever plays them: `AudioMixer.veto` drops any `breath.*` before it starts
(a server, `/playsound`, a datapack, an old client) and `RetiredSounds.stopAll` stops any still playing on every world
change, death and disconnect. The "Breathing & suit" volume became "Suit" (`audio.suit`); the old key is ignored and
dropped on the next save, every other key is kept. Oxygen use, warnings, suit cues and the danger music are unchanged.

## 73. The mix is fixed where a sound is played, not in the group defaults (Stage 7A)
The review (EBU R128 of the files × the volume each sound is played at; `tools/audio/mix_review.py`, AUDIO.md) found
repetitive sources too close to or over the music (−17.6 … −19 LUFS). Before → after: exosuit jump jets every 6 ticks
at 0.5 (five 1.5 s takes overlapping, ≈ −14.7 LUFS) → every 20 ticks at 0.45 (≈ −22.6); the rover driver's motor loop
0.08 + 0.55·speed and wheels 0.15 + 0.6·speed (together −21.5) → 0.06 + 0.42·speed and 0.1 + 0.45·speed (−24.1); the
server's rover motor for others 0.6 → 0.45; asteroid drill 0.5 → 0.35, Deep Drill 0.6 → 0.4 (heard for hours at a
base); exosuit drill loop 0.7 → 0.55. Group defaults stay 1.0 (suit 0.8): every client wrote its defaults to its
settings file on first start, so a new default would only reach players who never opened the settings, while a source
volume reaches everyone. Nobody has listened: this is measurement, not ears.

## 74. Oxygen warnings follow the time left, not the units left (Stage 7A)
The warnings promised "60 seconds" and "20 seconds" but fired at 60 and 20 O₂. Where breathing is faster (heat or cold
without Thermal Lining 2/s, a Mars dust storm ×1.5, both 2.5/s) the low warning came with 30 or 24 seconds left and the
critical one with 10 or 8; a player who stepped into a cold crater with 100 O₂ (already under the new 120-unit line)
heard nothing until the critical crossing. Before: thresholds 60 / 20 O₂, fired only on a crossing. After: thresholds
`ceil(60 × rate)` / `ceil(20 × rate)` O₂ at the second's average rate, fired whenever the level is worse than the last
warning the player heard (a transient per-player value, cleared on disconnect: nothing saved), and the message shows the
real time left (`after / rate`). Consumption itself is unchanged. The HUD readout still counts units as seconds (open,
GUI workstream; BALANCE.md §9).

## 75. Riders ride the drawn cab; seats hold the body; hulls longer than their hitbox probe for walls (Stage 7A)
*(Workstream 7A-vehicles; renumber at the merge if another Stage 7 decision took 72.)* Decision 62 left the planetary
vehicles' drivers report-only. They are now held to the same hard `check_occupants` as the spacecraft, and the models
were changed rather than the check: dashboards moved forward (rover 1, exosuit 2 texels) so the hands clear the tilted
displays, side consoles are low and beside the hips (the splayed legs pass in front of them), the Selkie's chin stops a
texel short of the feet over a footwell, its consoles are low and its seat is the pilot's own. Three rules follow:
- **The seated body faces the nose** in every seat (vehicles, spacecraft, chairs); only the head turns.
- **Riders ride the drawn body.** The rover's suspension, the exosuit's stride and a spacecraft's climb-out tilt the
  model while it is drawn; the seat, the seated body (drawn tilted about the seat) and the first-person eye follow
  exactly that motion (`CockpitVehicle.riderPitch/riderRoll`, `VehicleEntity.riderLift`), so the occupant stays where the
  generator checked them. The view direction stays the player's (no camera roll). It is client drawing state: a
  dedicated server uses the generated seat. Rejected: clamping the suspension (it is what makes the rover read as a
  vehicle on steps) and leaving the driver upright (up to a third of a block off the seat on a 1-block step).
- **A model longer than its square hitbox probes for walls.** Vanilla collision is a square box; the rover's nose is a
  block ahead of it and the Selkie's bubble 1.4 blocks (its pilot's eye could reach a wall's face). Thin columns along
  the nose and tail (generated hull extents, `VehicleSeats.*_NOSE/TAIL`) refuse the turn or move that would put them in
  a block above the climbable height; a step the hitbox is about to climb raises that height, so steps and staircases
  still work, and a ground vehicle always falls (never hangs by its overhang). Rejected: a hitbox as long as the model
  (4 blocks wide sideways too: the rover would stop fitting 3-wide tunnels and garages).
Exits never put you in a block or the vehicle; under water a spot with the head in air wins. Chairs seat the hips on the
cushion top (they sat 2.4–3.2 texels inside it). No ids, saved data or controls changed; no migration.

## 76. Large machines are real multi-blocks; old single blocks are assembled only into free air (Stage 7B)
The Fusion Reactor (2 × 2 × 2) and the Wind Turbine (1 × 3 × 1, blades sweeping the 3 × 3 around its top) became
multi-blocks rather than one block with an oversized model, so every cell collides as what it shows, blocks placement
honestly and can be clicked, fed and powered. The existing block stays the **controller** (same id, block entity,
inventory, energy, loot table); the other cells are new `fusion_reactor_part` / `wind_turbine_part` blocks with no item,
no data and no drop: breaking any of them breaks the controller once. A new block-state property `assembled` defaults to
false, so a reactor or turbine saved by Stage 6 loads as the **compact form** (the whole model at a smaller scale) and
behaves exactly as before. On its first tick after loading data without the new `StarhavenForm` field it is offered the
full form: assembled if every cell (and the turbine's blade sweep) is free **air** — it never replaces a block, a
flower, snow or water — else kept compact for good (logged as `[migrate]`). Because assembling only takes air, every
coolant block that touched an old reactor still touches the same side of the assembled one. The saved meaning of every
existing field is unchanged and the marker is per block entity, so the global `StarhavenDataVersion` is not bumped.
A code-placed controller (not loaded from a save) is never migrated. The assembled turbine looks for sky above its
nacelle and stops ("blades blocked") while anything stands in its sweep; its output formula is unchanged.

## 77. New geology goes in through the biome API, after the ores, and only into new land (Stage 7C)
*(Workstream 7C; renumber at the merge if another Stage 7 decision took 77.)* The 23 landforms of Stage 7C are five
data-configured Java features (`geology.GeologyFeatures`) whose per-world configurations are datapack JSON written by
`tools/data/generate_stage7_geology.py`. They are **added to the biomes through Fabric's biome API** (`GeologyWorldgen`,
one modification, one global order from the generated `GeologyTable`), not by editing the biome JSON files that six
older generators own: rerunning those cannot drop them, the cross-biome feature order stays acyclic
(`marsBiomeFeatureOrder` sorts all Starhaven biomes together), and old worlds get the features in their new chunks.
**Ore counts do not change**: chambers run in UNDERGROUND_DECORATION, after the ores, replace only the world's own rock,
and keep every vein they meet inside a one-block coat of rock (a knob or pillar in the chamber, never a floating block);
deposits run at the end of UNDERGROUND_ORES and replace only rock; spires and arches stand on top in VEGETAL_DECORATION.
Measured A/B on one seed (`runGeologyCheck` with and without `-PgeologyOff`): identical on six worlds, −0.0 to −0.5 % on
five (a vein from a neighbouring chunk decorated later cannot grow into a chamber's air). **Terrain shapes (density
functions) were not touched**: a changed height function would tear every border between old and new chunks.
Rejected: carvers (they would cut ores and run before them), a new structure type (a structure search per chunk), and
writing the features into the biome JSON.

## 78. Every orbit has its own catch; lunar and Mars orbit get the staging orbits' generator (Stage 7C)
The weak staging orbits get a purpose from what genuinely drifts through them (an Orbital Collector: debris, solar-wind
helium-3, Phobos dust, Io's sulfur, ring and comet ice, Ferrus' debris ring, Nyx's frozen Veil ice), never from ore
veins floating in space. The catch is slow (1–3 min per item at 40 E/t), loaded-only and capped at one stack, so it is
infrastructure, not a farm. Helium-3 is the only new material, and it has three uses. Small derelict satellites are a
feature of the orbit biomes; lunar and Mars orbit used a flat void generator, which never decorates a non-void biome, so
their dimension files now use `starhaven:orbit_void` like the other staging orbits. On loading an existing world the
game takes the mod's dimension definition and rewrites the copy in `level.dat` (checked on a copy of a 0.5.0 world), so
old worlds get wrecks in those orbits' new chunks too; existing chunks are untouched and both generators are empty
space, so nothing else changes.

## 79. Equipment is vanilla equipment; armour seals for vacuum only by giving up a spacesuit piece (Stage 7D)
*(Workstream 7D; renumbered from 77 at the merge with 7C. Names, abilities and numbers of the
families are spoilers: `docs/spoilers/STAGE7_SPOILERS.md`.)* The equipment families are ordinary vanilla tools and
armour: their vanilla item tags give every applicable vanilla enchantment (and refuse the rest, exclusivity unchanged),
enchanting tables, anvils (repair with the family's planetary material), Mending and armour trims, with no list of our
own to keep in step. Recipes are vanilla crafting-table recipes, taught by the vanilla recipe-book unlock advancement
the moment the player holds the material — no research, no Fabricator step — and the PDA handbook chapter of a family
stays hidden until one of its recipes is known (`handbook_gates.json`), so the guide never spoils what a player has not
found. Abilities use vanilla mechanisms within vanilla limits: armour protection against one kind of damage counts as
protection points added to the enchantments' before the vanilla cap (20 points, 80 %), set bonuses are transient
attribute modifiers, area and smelting abilities run through the player's own game mode and the block's own loot
table (enchantments, protection, durability and Fortune/Silk Touch behave as for a single block; nothing is
duplicated). **Spacesuit integration:** family armour never seals against vacuum and never supplies oxygen. A Suit Seal
Kit (Fabricator) fuses a piece with the matching spacesuit piece at a Smithing Table; the suit piece is used up and the
armour then counts as that suit piece in every suit rule (`Suits.isSuitPiece`), carrying the suit chestplate's
modules. Oxygen capacity, refills and every module requirement (heat/cold, pressure, radiation, radiant heat) are
unchanged. Rejected: armour that counts as a suit without consuming one (a free suit), armour holding oxygen (breaks
"oxygen is only moved"), a separate suit slot or second inventory (brief: no extra slots), and research-gated
equipment. New saved data: one item component (`starhaven:suit_sealed`); no migration.

## 80. Complementary and Distant Horizons are met half-way, from the mod's side only (Stage 7A-render)
Complementary's licence forbids redistributing modified copies, so Starhaven ships no patched pack and no files that go
inside it. Everything the mod can legitimately control it reports the way such packs expect, only while a pack other
than Starhaven Shaders is active (no change without shaders or with Starhaven Shaders): no cloud height in cloudless
dimensions, the world's own sky colour, untextured sky geometry drawn as textured custom sky. The rest is settings
(`COMPLEMENTARY.md`, our own options files in `release/Starhaven-Complementary-Settings.zip`); the pack's horizon fade
of custom sky (the planet below in orbit) stays a documented limitation. The celestial renderer is never disabled.
Distant Horizons is a compile-only soft dependency: void dimensions get an empty world generator (DH's rough generator
otherwise floods a layerless superflat with water at sea level −63) and the vessel interiors draw no LODs at all.

## 81. Fusion pellets need a Cryo Condenser step and come one at a time; their energy stays (Stage 7G)
*(Workstream 7G; BALANCE.md §9 flagged it.)* Before: 3 lunar ice crystals + 1 raw ilmenite (or 1 Helium-3 cell) made
**two** Fusion Fuel Pellets (4,000,000 E each), so 8,000,000 E cost 4 raw items — one pellet equalled 667 Fuel Cell
canisters, or 500 Atmospheric Processor canisters (50,000 fuel, at 8,000 E each with ice for water; 312 with a Water
Extractor's water at 12,800 E). After: every pellet blueprint (`fusion_fuel_pellet`, `fusion_fuel_pellet_helium3`,
`cryo_fusion_pellet`, `cryo_fusion_pellet_helium3`) makes **one** pellet and also needs **one Superconductor** (2
Conductive Alloy from the Arc Furnace → a Cryo Condenser on a frozen world): a pellet now costs ≈ 4⅔ raw items
including ⅔ of an iridium ingot from the belt, ~96,000 E of furnace and condenser work and a cold-world machine — 2.3×
the raw items and a production step on another world, so a fusion economy is a supply chain, not a pile of ice.
Pellet energy (4,000,000 / 10,000,000 E), the reactor's 800 E/t ceiling and its load-following are unchanged, so
every Stage 6 test, handbook line and the Infra check keep their numbers (`InfraGameTests` pins `PELLET_ENERGY`).
Rejected: lowering the pellet's energy (a reactor at full load would burn a pellet every 2 minutes — fusion would
cost more upkeep than the solar or geothermal it is meant to outgrow); a cap or extra input on the Atmospheric
Processor (it is the Stage 3 way home from Mars; Stage 3 tests and text pin its 8,000 E per canister and making it
dearer would hurt early Mars play to fix a late-game ratio); a per-day conversion limit (a hidden timer, against
"explains itself"). What stays: fusion-powered fuel is still cheap per raw item — but fuel itself is cheap by design
(1 ice crystal = 50 fuel at any Fuel Refinery, BALANCE §3); travel is gated by tanks, modules, drives, routes and
time, none of which a pellet buys. Existing pellets keep their energy; nothing saved changes.

## 82. Crossing between stars stays cheaper in fuel than crossing the solar system (Stage 7G)
*(BALANCE.md §9.)* A Wayfarer needs 1,536 fuel to Halcyon and 2,578 to Nyx but 4,320 to Mars orbit and 5,973 to Saturn
orbit, because the Interstellar Drive's ×0.4 fuel factor (Stage 5) lets the fold field do the work. Kept: the gates to
another star are the Interstellar Drive (138 raw items), a charted route (capstone or a 15–20 min survey), and 20–32
minutes of travel — not fuel, which is cheap everywhere (decision 81). Changing it would move Stage 5/6 constants that
`PropulsionGameTests.existingEnginesKeepTheirEffects` pins and the handbook quotes, and would make the outer solar
system (Saturn, Titan) easier relative to the stars only by making the stars dearer. Revisit with players.

## 83. Automation reaches only what it touches; the Excavator digs only natural ground nobody built on (Stage 7G)
*(Workstream 7G, `docs/STAGE7_AUTOMATION.md`.)* Seven machines (Crop Harvester, Excavator, Transfer Node, Sorting Hub,
Storage Vault, Induction Furnace, Auto-Fabricator) give moderate local automation after the Moon. Items only move
between blocks that touch, through the Fabric Transfer API and each inventory's own sides, one transaction per move
(no duplication; other mods' storage works); filters hold ghost items. No item network, no remote access, no
cross-dimension links, no chunk loading, no upgrades or tiers. The Excavator digs a visible, explicit square (outline
in the world, starts only on Start) and only natural ground (a tag of natural blocks, never cobblestone/bricks/planks/
glass), never a block someone placed or anything touching one, never a block entity or what touches one, never
anything touching a fluid (pits never flood), never bedrock, never a protected area (`ExcavationRules.protect`, for
Stage 7E's ruins). "Someone placed it" is recorded per chunk (`PlacedBlocks`, a versioned chunk attachment written by
a `BlockItem.place` mixin, cleared when the block is broken by hand) — new saved data in chunks people build in, no
migration (old builds are simply not recorded; documented limit). Rejected: restricting to worldgen tags alone
(player stone walls would be dug), a whitelist of positions chosen by hand (tedious), recording every block change
(cost). The Crop Harvester is generic (CropBlock / `age` property / tags) so other mods' and Stage 7F's crops work
without naming them, and never speeds growth. The Auto-Fabricator makes only blueprints its chooser has unlocked
(checked on the server when chosen) and takes all ingredients at the end of a run or none. The Storage Vault never
needs power to store or take (only Sort draws 200 E): a flat battery never locks items away. Fluid automation was not
added (existing water/fuel/oxygen networks suffice).

## 84. Hand-built rooms are habitat modules with a measured shape; 7H adds data without a version bump (Stage 7H)
*(Workstream 7H, `docs/STAGE7_HABITATS.md`.)* A room built from any blocks becomes a `SEALED_ROOM` module of the
existing `HabitatManager` once an Atmosphere Controller in its wall has flood-filled it and found it closed (2–2,048
blocks of air, 40 across, 10 O₂ per block like prefab modules). Reusing the module store means oxygen, distributors,
plating, occupants, breach venting, joining through ports and saving all work unchanged; a second "room manager" would
have duplicated habitat state (rule: one authoritative copy). The controller re-checks every 2 s and at once when a
block next to a room changes (only loaded controllers are poked), and an open room is kept but unsealed so its air and
plating survive a broken wall (no repair chore: close the gap and it holds air again). Rejected: sealing by "enclosed
volume" without a block (no place to show leaks or status), rooms detected from any block placement (cost, surprises).
Saved meaning is unchanged, so `StarhavenDataVersion` stays 4: the new fields (a room's "Room" shape and "Open" flag,
the controller's room id, an Odyssey's "Look") are optional and absent in older data, and `starhaven_environment` is a
new store written with the version. `HabitatGameTests.habitatDataFromBefore7HLoadsUnchanged` loads version-4 data and
checks its meaning; a room module without its shape is dropped on load and measured again.

## 85. Room purposes are small, visible, base-only advantages, never requirements (Stage 7H)
Purposes come from block tags (`starhaven:room/*`), so vanilla and other mods' beds, chests and crops count. Each gives
one modest thing a ship never gets (§73): quarters heal on rest, laboratories research 1.5× (2× in orbit), workshops
make the Auto-Fabricator a third faster and turn a nearby Docking Port into a repair bay (1 % hull per 5 s for 2,500 E,
only flight wear; the Shipyard overhaul is unchanged), greenhouses grow trays faster, observation decks let a telescope
work under a roof. A planned "storeroom" purpose was dropped because it gave nothing real. Purposes never apply aboard
vessels. Nothing requires a purpose, and no purpose produces anything by itself (research, fabrication and growth still
need their machines, power and inputs; everything pauses unloaded).

## 86. Environmental events: announced, survivable by preparation, only where someone is, never break a base (Stage 7H)
Two new events — solar flares (radiation outdoors, solar panels off) and meteor showers (strikes near people under the
open sky) — on airless inner-system worlds and orbits; Mars keeps its dust storms (Stage 3) rather than getting a
duplicate. Each starts with a 60–90 s warning (HUD banner with countdown, chat, sound, one-time hint) and lasts 60–90 s;
a world's event clock only runs while a player is in it (first event after 30–75 min there, then every 45–90 min), so
unloaded worlds never catch up. Meteors never break or place blocks and never land within 4 blocks of a habitat; flares
only affect people out of shelter. Protection is preparation the player already knows (Radiation Lining, a roof,
batteries, an oxygen reserve), shown on the room screen. The game rule `starhavenEnvironmentalEvents` (default on)
turns off flares, meteor showers and new Mars dust / Jovian radiation storms. Rejected: hull damage and repair (the
brief forbids routine destruction and chores), events in unloaded worlds (no offline effects), random events without
warning.

## 87. The Odyssey's customisation is its lighting, chosen by its owner or captain (Stage 7H §75)
Six light colours for three zones (decks and bridge, hangar and bays, crew quarters), one small saved number per vessel
("Look", 4 bits per zone), applied client-side by a block colour provider on the Odyssey's existing ceiling lights and
light strips (whose models got a tint index). No new blocks, no interior rebuilding, no per-player state; everyone
aboard sees the same ship. Rejected for 7H: swappable furniture or rooms (the interior is one generated design with
anchors other systems depend on), paint for the exterior model (art cost, little play value).

## 88. Ancient ruins are vanilla structures in new land; wards cover rooms, not land, and are found from the chunk (Stage 7E)
*(Workstream 7E, `docs/STAGE7_EXPLORATION.md`; details that would spoil play only in `docs/spoilers/STAGE7_SPOILERS.md`.)*
Ruins are one custom structure type whose single piece rebuilds a deterministic plan (design, world palette, origin,
rotation, seed) and places it chunk by chunk, so they appear only in newly generated chunks: an existing world needs no
migration and nothing is ever placed into old land. Protection ("wards") covers only puzzle rooms, sealed chambers and
guardian arenas plus a two-block shell, and is found through the chunk's own structure references — never a whole
ruin, never land round it, never a base, and never a chunk generated before 0.7. Wards stop mining, building, liquids,
explosions and pistons, never movement or use; seals only open; a GameTest walks every standing place in every warded
room of every design and finds a way out. Completion is saved per world (`starhaven_ruins`, versioned). Guardians are
never saved (a restart or an empty arena resets the fight; nobody is ever trapped mid-fight), and rewards are claimed
per player once from a reliquary (no item is shared between players, nothing can be claimed twice). For Stage 7G the
ruins register one `ExcavationRules.protect` rule: the Excavator never digs inside any ruin piece's box (plus one block),
solved or not, nor through an active ward. Rejected: a ruin locator or scanner (natural discovery only), warding whole
ruins or areas round them (would block ordinary play and bases), retrogenerating ruins into old chunks (risks
destroying builds), saving guardians (duplication and stuck fights after restarts).

## 89. No manual local flight: ground maneuvering, pad trips and orbital repositioning, every launch a sequence (Stage 7K)
*(Workstream 7K-flight, `docs/STAGE7_AMENDMENT_FLIGHT.md`; supersedes the Stage 5 "arcade local flight" allowance.)*
Free local flight (G to fly, L to land) let a ship hop over every cliff, ravine and biome, which made rovers, exosuits
and the jetpack pointless and skipped the planet itself. It is gone. A ship moves in exactly three ways inside one
dimension, and all three are server-authoritative (the client only sends which keys are held; the server moves the
ship in every state, so there is no hand-over of control and the 0.5.1 landing-shake bug cannot come back):
**ground maneuvering** (G on a landed ship: a hover of 1.4 blocks, never over 3, slower than walking, turning in place,
within 24 blocks of the last real landing spot, following the ground a step at a time — no cliffs, drops or water,
collisions with blocks, ships, vehicles and creatures — burning a little fuel; G again sets it down),
**landing-pad trips** (only to surface Docking Port pads the player stood at and established on the port's "Pad trips"
page — size, obstruction and open sky checked; a custom name from whoever looks after the pad; fuel and time by
distance, always below the price of a trip by orbit; at least 24 blocks, closer is maneuvering), and **orbital
repositioning** (Navigation's Surface tab: eight directions at fixed distances — 500 to 4,000 blocks on a surface,
150 to 1,200 in an orbit — at the full take-off-plus-landing price; the landing site is searched on dry, open ground
near the chosen point; the map shows nothing but where and what it costs, so no structure, ore or creature is ever
revealed). Local trips reuse the journey lane: crew and passengers stay aboard, cargo, fuel, air and the interior
travel as one entity, and a restart mid-crossing resumes like any journey. Every launch (journeys, pad trips,
repositioning) is the same sequence: a 5 s countdown (the fuel is held back, G aborts and gives it back, a save during
the countdown stores full tanks and loads landed), ignition with a 1.5 s hold-down, a slow lift-off that accelerates
and pitches over, then the lane; every landing is a descent burn, dust and touchdown. Camera shake follows the phase
and is scaled by the vanilla Screen Effect Scale and a `client.reduced_motion` option. The visible phase is published as
`SkylarkEntity.FlightPhase` with `phaseProgress`, derived from the synced state and its tick count, so the external ship
assets animate against fixed names. Saves: data version 7 (`NO_LOCAL_FLIGHT`) sets any ship saved in manual flight down
where it is (moved to dry ground first if it hovered over water or nothing), with fuel and crew untouched; a lift-off
interrupted by a restart refunds its fuel. Two things that needed local flight are automated: the Stage 7C
**derelict satellites** in staging orbits become destinations once a player has sighted one (within 96 blocks; stored as
`KnownWreck`, listed only for those who saw it) and a short timed hop parks the ship 12–26 blocks beside it for a
tethered spacewalk; **Odyssey hangar bays** are reached and left by journeys (Sol tab, assisted docking) and bay to bay
by a pad trip in the hangar. Rejected: keeping manual flight behind an upgrade (still bypasses the
planet), a free-form map click for repositioning (an exploration oracle), vertical controls while maneuvering (that is
flight again), letting the client move the ship (the old desync), and listing wrecks nobody has seen (a salvage
radar).

## 90. Sky light is looked up per pixel, never carried in vertex colours (Stage 7A sky fixes)
Player report: the lighting on Earth (seen from the Moon, Complementary Reimagined loaded) broke into big sawtooth
triangles along the day/night terminator. Cause: `CelestialRenderer` lit every planet and moon per vertex (the light
in the vertex colour of a coarse camera-facing cap, 18 × 40 quads for a body in the sky), and Complementary's
`gbuffers_skytextured` declares the vertex colour `flat` (and ignores its alpha), so each triangle took the light of
one corner; without shaders the same mesh interpolated a smoothstep across 9° quads. Rule from now on: **sky geometry
carries no light in its vertex colours.** A body is drawn in one flat colour and its light comes from texture lookups
(`SkyLight`: night-side darkness by n·sun and ambient, the atmosphere's haze by n·sun and fresnel, its back-lit rim),
because texture coordinates are interpolated per pixel in every pipeline. City lights, which need a second texture,
are drawn on their own mesh of rings of constant n·sun (their fade steps ring by ring even when flat). The shadow
pass, whose darkness is texture alpha, uses vanilla's `position_tex` shader with its colour as the shader colour:
`position_tex_color` discards every pixel under alpha 0.1, which cut the soft start of the shadow off into a visible
step on the lit side (Mars, Saturn and Jupiter showed it from orbit). Rejected: a
finer mesh (180 k triangles for the Earth from the Moon to hide flat shading), a custom core shader (Iris would not
treat it as sky), destination-alpha compositing (packs own the framebuffer format).

## 91. Journey skies follow parallax along a course (Stage 7A sky fixes)
Player report: flying from the Earth to the Moon, the Earth moves the wrong way. The Stage 6 journey sky blended the
place left from below the ship towards the starboard quarter *above* the horizon (azimuth 112°→140°, elevation
+18°→+12°), so from the cockpit it swung sideways and rose. Now every journey has a `course` (azimuth −20°, elevation
+8° from the heading, in `skies/transit.json`): the destination grows out of the course point and only near the end
slides to where its own sky will show it; the place left turns along the great circle towards the opposite point,
its angle from that point shrinking as 1/distance² (distance from its angular size; squared like the destination's
approach, so by mid-journey it sits just below the horizon behind the ship, where aft windows and shader packs still
show it, instead of still 26° down), so it slides under the ship and falls back behind it, below the horizon, while it
shrinks; the interstellar origin star falls back to the same point
and star streaks race out of the course point. The cost: from a Wayfarer's side windows (which sit above eye level)
the place left is seen only up close to the aft starboard windows; physical readability won over the Stage 6 window
placement. The course is a little to port and above the nose (+8°), so the destination stays in every forward window
and stays above the horizon, where shader packs that fade custom sky below it (Complementary) still draw it; the
place left ends low on the starboard quarter (azimuth 160°, 8° below) rather than hidden straight behind the engines.

## 92. Foreign shader packs get dimension-specific settings, built automatically per Starhaven dimension (Stage 7A sky fixes)
Player report (Complementary Reimagined **r5.4**): during journeys "Earth appears distorted, there is a massive jagged
surface underneath the spacecraft, and space has excessive atmospheric fog". Reproduced in a real client (Complementary
alone, with Distant Horizons, Starhaven Shaders, no shaders; `docs/TESTING.md`, *Stage 7A sky fixes*): the jagged
surface is Complementary's own blocky volumetric cloud layer, the fog its light shafts plus border/atmospheric fog,
the distortion its custom-sky treatment of Starhaven's planets (and, from the Moon, the flat-shaded terminator of
DECISIONS 90). Neither Distant Horizons nor the depth buffer, draw order or coordinates caused it: with Starhaven
Shaders or no shaders the same journey is clean, and DH only stretches the same clouds further out. The 0.7.0 fix (a
cloud height of 10⁷ through Iris' `cloudHeight`) works for r5.10 but **r5.4 ignores `cloudHeight`** and draws its
clouds at a fixed y 192 — twelve blocks above the transit lane (y 180) and 128 above every vessel cell. Complementary
maps every unknown dimension to its Overworld programs and none of these effects can be turned off from outside them;
its options are global, so turning clouds off for space would also take them from the Overworld.

Decision: when Iris builds the pipeline for a **Starhaven dimension** while a pack other than Starhaven Shaders is active,
it builds it from a second copy of the same pack with the user's own settings plus a few overrides
(`client.compat.IrisSpacePipelines`, injected at the head of Iris' `createPipeline` by `mixin.iris.IrisPipelineMixin`,
a mixin applied only when Iris is installed and reached entirely by reflection — Iris stays optional). Airless places
(orbits, the vessel interiors and transit lane, deep space, the Moon and other airless worlds): clouds, light shafts,
border and atmospheric fog, aurora, pack nebulae, rainbows and the pack's stars off, sun/moon style *Reimagined* and its
hard horizon cut off. Worlds with air: only the pack's clouds off (and the sun/moon style). Only options the pack
really has, with values it allows, are set; lighting, shadows, ambient occlusion, reflections, water, bloom and
anti-aliasing stay exactly as the user set them, and every other dimension (the Overworld included) keeps the pack
untouched. DH's own cloud objects are cancelled in Starhaven dimensions too (`DhCompat`). Rejected: toggling shaders off
during travel (what the player asked us not to require; seconds of recompiling on every journey and no Complementary
lighting), changing the pack's option file (global, and the user's file), shifting Iris' camera uniforms so the
clouds move out of sight (breaks world-space effects, and fog and light shafts stay), moving the transit lane (owned by
the ship workstream; vessel cells would still sit under the clouds), and shipping a patched pack (licence).

## 93. Starhaven's sky bodies use the pack's moon stage in those pipelines (Stage 7A sky fixes)
Complementary treats custom sky textures ("Custom Sky") as `colour² × smoothstep(√(view·up))`: the destination 8°
above the horizon came out at a tenth of its brightness (the Moon ahead of a Skylark was a dark disc) and anything
below the horizon vanished. Its moon stage keeps the colours (bright parts ×1.3, dark ones darker) and, with
`SUN_MOON_HORIZON` off, fades only gently below the horizon. So, in a space pipeline built under DECISIONS 92 (and only
there), Starhaven sets Iris' render stage to *moon* while it draws its suns, planets, moons, rings and their
atmospheres (`IrisSpacePipelines.bodiesBegin/End`, the same `setPhase` call Iris makes for the vanilla moon), and
forces the *Reimagined* sun/moon style there (Unbound's styles discard the moon stage). The starfield, galaxy band and
nebulae stay "custom sky". Accepted limit: the pack still fades whatever is well below the horizon (about a tenth of
its brightness at −30°), so on a journey the place left fades as it sinks behind and below the ship; without shaders
and with Starhaven Shaders it stays fully visible.

## 100. Animation states reach clients by the smallest fitting channel, only when they change (Stage 7J)
The 39 animation states the server knew but clients did not (ASSET_MASTER_LIST "Code gaps") are now sent, each by the
cheapest channel that fits what it is. A **visible machine condition** that is also useful to every client and to
resource packs is a block state with a default, so old saves load unchanged: Lightning Harvester `charge` 0–4 (as the
Battery), Deep-Space Relay `mode` 0–2, Project Console `progress` 0–8, Odyssey Reactor `lit` (it used to glow at full
light always). A **number only a renderer needs** goes in the block-entity update tag, re-sent only when it changes
(generator output steps, the Geyser Tap's surge step, the Battery's flow, the Sorting Hub's face modes, the Ship Oxygen
Tap's switch, the Crop Harvester's pick counter and cursor — at most twice a second while picking; the client advances
the cursor itself in between). A **moment** (a strike captured, a suit refilled, a vault sorted, a screen opened) is a
vanilla block event, as a chest's lid: one small packet to players within 64 blocks when it happens, recorded on each
client by a `BlockEventClock`, nothing saved. A creature's bite is an entity event (byte 4). Entity flags that
change rarely are synched data (shuttle `DOCKED`, exosuit `JETS`). Where every client can work the value out from
motion it already sees, nothing is sent (the rover's steering, read from its turn rate). Rejected: a periodic
full-state broadcast (traffic for nothing while idle) and new block states for values that change many times a second
(chunk re-meshing on every change).

## 101. A model drawn off-centre is centred by the renderer, not by moving parked ships (Stage 7J)
The Skylark (Z −54..+38 px) and Condor (Z −87..+52) models put their centre 0.5 and 1.09 blocks nose-ward of the
entity origin, so a parked shuttle's nose hung over the pad's end (14 and 15 px). The ship's footprint, pads, dock
geometry and collision are all centred on the origin and stay so; the renderer moves the drawn hull by
`ShipClass.drawnOffset()` toward the tail and every seat moves with it (seats in `CockpitSeats` stay model-relative, so
`check_cockpit`/`check_occupants` still hold). The Condor now fits its pad; the Skylark overhangs each end by 6 px and
each wing tip by 3 px, which only a model inside its target envelope can fix. Rejected: shifting `Docks.park` (it would
fix docks only, not landings on pads, Odyssey bays or the footprint checks) and re-generating the models with moved
geometry (the delivered models will be redone to the spec's centred envelopes anyway; a delivered centred model sets
its `drawnOffset` to 0).

## 102. Jetpack flames: the wearer's client says when it fires, the server checks and tells those who see the wearer (Stage 7J)
Thrust is client-side (it moves the local player), so only the wearer's client knew when the jetpack fired. Now it
sends `JetpackState(on)` when thrust starts and stops; the server accepts "on" only with a jetpack worn, fuel left and
not riding, and forwards `JetpackFlames(entity, on)` to the players tracking the wearer (and to anyone who starts
tracking a firing wearer). The flames go out on the server after 30 ticks without a fuel report, on landing or when
the jetpack is taken off, so a lost packet cannot leave them burning. Two packets per burst, nothing while idle.

## 94. Every crafting-type recipe joins the recipe book by its own ingredient; the Fabricator keeps its padlocks (Stage 7I)
*(Checkpoint 7I, `docs/STAGE7_PROGRESSION.md`.)* Before 7I only the 7D equipment recipes were ever added to a
player's recipe book; the other 130 Starhaven crafting, cooking and stonecutting recipes worked but were invisible.
Each now has a vanilla-style unlock advancement (no display, under `minecraft:recipes/root`), written by
`generate_stage7_progression_data.py` from the recipe files themselves: the recipe is taught the first time one of its
ingredients is in the inventory, Starhaven ingredients preferred when the recipe has any (so Martian glass appears with
Mars dust, not with every sand). Rejected: unlocking everything at the start (the book would list alien recipes before
their worlds are known), research-gating vanilla recipes (crafting by hand must keep working: `doLimitedCrafting` stays
off), a Starhaven-specific recipe list for crafting tables (duplicates the vanilla book). Fabricator blueprints keep
their own visible padlock with its reason (discovery or research) and the Galley lists every dish: both already show
what is missing. A GameTest fails for any recipe without a reachable, relevant unlock.

## 95. The Discovery Log records ruin tiers and worlds found, never where; no version bump (Stage 7I)
7F kept ancient ruins out of the log. 7I adds a "Ruins" page because "what have I found" is useful for a
completionist, but only in the terms the public exploration page already uses: six tiers, and the worlds on which the
player has *walked into* one. A tier not found yet is "???" with a general note (ruins are found by looking), never a
world, a count per world, a direction or a list of which worlds have vaults or great sites (spoiler policy). The record
is the structure's id path (`ruin_<tier>_<world>`) added to the player's existing discovery list the first time they
stand inside one of its pieces (the 7E hint check every 2 s), the same mechanism as 7F's `seen_`/`found_` ids. Saved
meaning does not change (a new id in an existing list), so `StarhavenDataVersion` stays 7 and there is no migration;
players who explored before 7I fill the page on their next visit (there is nothing to convert from). Rejected: storing
coordinates of found ruins (a map of ruins is what the exploration design avoids), per-ruin progress (puzzles, wards
and reliquaries already keep their own state per ruin and per player).

## 110. Radiation is removed from Starhaven (player request, 2026-12-06)
A player asked: "remove radiation please its annoying". Radiation was a dose (0 – about 300+) that rose during
spacewalks in orbit, on Mars' surface, at Mercury, in the Jupiter system (also inside unlined habitats), near the cracked
reactor at Threshold Station, at Erebus and outdoors in a solar flare, faster in Jovian storms; at 300 it caused
Weakness and Hunger until it faded (3 a second once out of exposure). It added a gauge and a HUD line to watch and three
pieces of gear to buy, but no decision: the answer was always "fit the shielding", and it duplicated oxygen as the
"get back inside" clock. So it goes entirely: no dose, no sickness, no HUD/PDA gauge, no radiation hazard on any place
(`Planet.Hazard.RADIATION` removed — it was never saved), no shielding requirement on any route (the Jupiter system
needed Ship Upgrade: Radiation Shielding). `PlayerData` no longer has the `radiation` field: older saves' key is
ignored on load and dropped on the next save. The player store goes to data version 8 (`DataVersions.NO_RADIATION`)
with a one-time migration (DECISIONS 111). Oxygen, cold, heat, pressure, toxic air and gravity stay as they were.
Rejected: a game rule or difficulty toggle (two ways to play to test and document for a mechanic nobody wanted), and
keeping the dose but making it slower (still a gauge to watch, still gear to buy).

## 111. Radiation gear is retired like the Recovery Beacon; what players own is refunded
Following DECISIONS 49, every id stays registered (`suit_radiation_shielding`, `upgrade_radiation_shielding`,
`habitat_radiation_lining`, the `radiation_ward` effect, the `radiation_ward` / `long_radiation_ward` potions, the
`research_jovian_radiation` research and the `RADIATION` habitat plating / ship upgrade constants, which are saved by
ordinal or name). Nothing makes them any more (no Fabricator recipe, no salvage-archive recipe at Threshold Station,
no brewing mix), they are hidden from the creative tab, their tooltip says they are no longer needed, and using one
salvages it into what it cost: suit module → 4 titanium, 2 gold, 1 circuit board; ship upgrade → 3 iridium,
6 titanium, 2 water canisters; lining (made two at a time) → 1 structural panel each, 1 iridium + 1 water canister per
pair (rounded up). A suit module still installed in a suit is taken out and refunded the first time the suit is worn
(and in the migration), freeing the slot. Radiation Ward potions in a player's inventory become Awkward Potions of the
same bottle plus the Vitalis Root they were brewed with; tipped arrows become plain arrows; the inert effect is
cleared. An upgrade still installed in a ship does nothing (it fits no ship class any more) and the Shipyard Console
takes it out as before; lining already fitted to a habitat module stays fitted and does nothing. Research keeps its
id: the Jovian research is shown as "Jovian Magnetosphere" and now unlocks a Jovian Energy Cell recipe (two energy
cells from iridium, sulfur and a battery) so the magnetometer sample still has a use; Earth observation (which
unlocked the suit module) is knowledge only, like other observations. No 7D equipment ability or 7E reward depended on
radiation, so nothing needed replacing there.

## 112. The Jovian radiation storms are removed
Their only effect was a faster dose in the Jupiter system. No messages, no hint, no HUD notice; the game rule
`starhavenEnvironmentalEvents` keeps its other meanings (DECISIONS 86, 113).

## 113. Solar flares stay, as a power event only (amends DECISIONS 86)
Flares had two effects: a dose outdoors (4 a second; 1 with shielding or in an unlined habitat) and solar panels
tripping off for 90 s. The second is a real preparation decision (batteries, a generator), so flares stay with exactly
their old schedule, warning, HUD banner, sound, advancement and game rule, but harm nobody. Their texts now say so, and
the Atmosphere Controller's room screen shows one "solar panels trip off, keep batteries charged" line instead of the
lining lines. Meteor showers and Mars dust storms are unchanged.

## 114. Threshold Station's cracked reactor core is harmless decoration
`leaking_reactor_core` (id kept, shown as "Cracked Reactor Core") stays in the generated station (structure layout
unchanged, so old worlds and new ones match) and keeps a faint glow and hum, but does nothing. The station keeps its
other two hazards (the hull breach and the arcing conduits). Rejected: swapping it for another hazard block (it would
change already-generated sites and add a third copy of a hazard the station already has).
