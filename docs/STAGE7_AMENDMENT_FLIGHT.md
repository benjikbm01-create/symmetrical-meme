# Stage 7 amendment — spacecraft movement and relocation overhaul (player brief, 2026-12-06)

This amendment overrides the previous Stage 7 requirement to preserve unrestricted local spacecraft flight (and the
Stage 5 "arcade local flight inside one dimension"). Status lines are added below as the work lands.

## The player's words (verbatim)
Remove manual local spacecraft flight entirely. It is too overpowered and undermines planetary exploration.

* Remove the G/L local flight controls and associated functionality.
* Preserve destination-based navigation, timed journeys, automated takeoffs, landings and docking.
* Preserve fuel consumption and travel requirements.
* Keep manually controlled rovers, exosuits and submarines.
* Remove outdated flight instructions, tooltips and keybinds.
* Ensure existing spacecraft and survival saves remain functional.

Unrestricted local spacecraft flight is too overpowered. It allows players to bypass planetary terrain, environmental
challenges and exploration. It also makes rovers, exosuits and jetpacks significantly less useful.
Remove unrestricted manual spacecraft flight and replace it with the following three systems.

### 1. Ground maneuvering
Allow players to reposition spacecraft for parking and docking. Requirements:
* Movement speed slower than ordinary walking.
* Maximum hovering height of approximately three blocks above suitable terrain.
* Forward, backward and sideways movement.
* Controlled spacecraft rotation.
* Precise positioning on landing pads.
* Proper collision detection.
* Minor fuel or power consumption.
* No unrestricted vertical movement.
* No flying across large cliffs, ravines or mountains.
* Limit maneuvering to a small area around the original landing position to prevent abuse.

This system should feel like parking a spacecraft rather than flying one.

### 2. Landing pad transportation
Allow spacecraft to automatically travel between registered landing pads on the same planet. Players must physically
visit and establish each landing pad before it becomes available as a destination. Requirements:
* Custom landing pad names.
* Registered coordinates.
* Clear destination selection through the navigation interface.
* Distance-based fuel consumption.
* Distance-based travel duration.
* Automated takeoff, transportation and landing.
* Appropriate spacecraft size requirements.
* Landing obstruction detection.
* Passenger support in multiplayer.
* Preservation of cargo, fuel, oxygen and spacecraft interiors.

Players must remain aboard during transportation. Do not allow mid-flight exiting or manual steering. Do not implement
remote spacecraft recall or automated cargo transportation. This should reward players for exploring planets and
building transportation infrastructure.

### 3. Orbital repositioning
Allow players to return to orbit and subsequently land in a different region of the same planet. Requirements:
* Select approximate planetary landing coordinates or regions through navigation.
* Validate the destination before departure.
* Find suitable, unobstructed landing terrain.
* Respect spacecraft size and environmental requirements.
* Consume normal takeoff and landing fuel.
* Use existing timed journey mechanics.
* Clearly communicate travel duration and fuel requirements.

Do not automatically reveal undiscovered ruins, resources, bosses or other hidden locations through landing selection.
Landing in unexplored regions should remain part of the exploration experience.

### 4. Remove unrestricted local flight
Remove or repurpose the existing G/L controls associated with unrestricted flight. Remove all functionality that
allows spacecraft to: freely fly across planetary surfaces; hover indefinitely at arbitrary altitudes; bypass terrain
and environmental challenges; follow unrestricted manual flight paths; function as unlimited personal exploration
vehicles. Preserve cinematic takeoffs, landings, automated transportation and existing interplanetary and interstellar
journeys.

### 5. Preserve planetary vehicle usefulness
The following must remain manually controllable: Rover, exploration exosuit, Selkie submarine, jetpack and existing
personal movement equipment. These should remain the primary methods of exploring planetary environments after landing.
Spacecraft are primarily for transportation between destinations, not unrestricted surface exploration.

### 6. User experience
Make the new systems intuitive. Update: navigation interfaces, controls, keybinds, PDA instructions, tooltips, in-game
handbook, landing pad interfaces, relevant advancements. Clearly distinguish ground maneuvering, landing pad
transportation and orbital travel. Do not introduce unnecessary menus or complicated controls.

### 7. Compatibility and testing
Preserve all existing spacecraft and survival saves. Test: ground maneuvering on flat and uneven terrain; collision and
obstruction detection; landing pad registration; automated transportation; orbital repositioning; fuel consumption;
passenger synchronization; spacecraft inventory persistence; spacecraft interior persistence; disconnecting during
transportation; saving and restarting during transportation; dedicated-server compatibility; potential movement and
fuel exploits. Ensure spacecraft cannot be duplicated, lost or stranded because of the new movement system.

### Final instruction
I still want spacecraft to be convenient and satisfying to use, but I do not want them to eliminate the need for actual
planetary exploration. Keep spacecraft transportation cinematic, balanced and intuitive. Integrate these changes into
Stage 7 without removing unrelated functionality or restarting the project.

## Also requested with it
* "the takeoff is kind of underwhelming you just like float up maybe a countdown and a more realistic animation"

## Status
✅ Implemented (workstream 7K-flight; DECISIONS 89; test results in `docs/TESTING.md`, "Stage 7K"). 🛠 marks what is not.

- ✅ **Manual local flight removed.** The Stage 5 G/L flight is gone; the key id `key.starhaven.takeoff` is kept (so a
  player's binding survives) and now means *ground maneuver / set down / abort the countdown*; `key.starhaven.land` is
  retired (no function). Data version 7 (`NO_LOCAL_FLIGHT`): a ship saved in manual flight sets down where it is on
  load (moved to dry ground if it hovered over water or nothing), fuel and crew untouched.
- ✅ **Ground maneuvering** (`ship.Maneuvering`): G on a landed ship, 1.4-block hover (never over 3), 2.2 m/s (walking
  is 4.3), W/S move, A/D turn, Sprint + A/D slide, within 24 blocks of the last real landing spot, follows the ground a
  step at a time (no cliffs over 1.2 blocks, no drops, no water or lava), collides with blocks, ships, vehicles and
  creatures, burns 0.25 fuel/s hovering plus 0.25 fuel/s moving; G again sets it down (onto a pad within 2 blocks).
- ✅ **Landing-pad trips** (`ship.LocalTrips`): only to surface Docking Port pads you visited and established (the
  port's "Pad trips…" page, custom name); fuel and time by distance (never above the orbit price), size, obstruction
  and open sky checked before departure and at ignition; crew, passengers, cargo, fuel, air and interior travel as
  one entity through the journey lane; no stepping out, no steering; a restart or disconnect mid-trip resumes.
- ✅ **Orbital repositioning**: Navigation's Surface tab, eight directions × four distances (500–4,000 blocks; in an
  orbit 150–1,200), normal take-off + landing fuel, validated before departure, the landing ground surveyed at
  ignition (dry, level, unobstructed, open sky within 48 blocks of the point; none → called off, fuel back). The map
  sends only coordinates, fuel and time: no structure, ore, ruin, boss or creature is looked up or revealed.
- ✅ **Launch sequence**: 5 s countdown (fuel held back; G aborts and returns it), ignition with a 1.5 s hold-down,
  lift-off that accelerates and pitches over, the lane, a descent burn from 90 blocks, dust and touchdown. Camera shake
  scales with Screen Effect Scale and `client.reduced_motion`.
- ✅ **Derelict satellites** (7C `OrbitalWreck`, which needed local flight): a wreck within 96 blocks of a player in an
  orbit is *sighted* (message + hint; `space.KnownWreck` in the space store) and from then on Navigation's Surface tab
  in that orbit lists it for that player; a short timed hop (pad-trip fuel and time) parks the ship 12–26 blocks
  beside it, the rest is a tethered spacewalk. Navigation never lists a wreck nobody has seen.
- ✅ **Odyssey hangar bays**: docking into a bay from outside and leaving it are journeys (Sol tab, assisted docking,
  unchanged); bay to bay inside the hangar is a pad trip (Surface tab). `OdysseyEntity`'s bounding box is untouched.
- ✅ Rovers, exosuits, the Selkie and the jetpack stay manual (no code change).
- ✅ Text: hints, handbook chapter `local_flight` ("Ground maneuvering and local trips"), PDA, advancements (Steady
  Hands, Port of Call, Short Hop, Over the Horizon), tooltips and every "local flight" sentence in other chapters.

### Synced states for the ship assets (contract: do not rename)
All on `SkylarkEntity` (`com.starhaven.ship`), the same on the server and every client:

| Name | Kind | Values / meaning |
|---|---|---|
| `State` (synced `STATE`, ordinal, saved: append only) | enum | `LANDED`, `LAUNCHING`, `TRANSIT`, `ARRIVING`, `FLYING` (retired, never entered), `DESCENDING`, `COUNTDOWN`, `MANEUVER` |
| `stateTicks()` (synced `STATE_TICKS`) | int | ticks in the current state |
| `FlightPhase flightPhase()` | enum, derived | `PARKED`, `COUNTDOWN`, `IGNITION`, `LIFTOFF`, `CRUISE`, `DESCENT_BURN`, `TOUCHDOWN`, `HOVER`, `SETTLING` |
| `phaseProgress(float partial)` | float 0..1 | through COUNTDOWN (100 t), IGNITION (30 t), LIFTOFF (110 t), CRUISE (the crossing), DESCENT_BURN (150 t), TOUCHDOWN (20 t); 0 for PARKED, HOVER, SETTLING |
| `Maneuvering.Limit maneuverLimit()` (synced `LIMIT`) | enum | why the last maneuvering move was refused: `NONE`, `RADIUS`, `CLIFF`, `DROP`, `WATER`, `OBSTACLE`, `BAND` |
| `maneuverAnchor()` (synced `ANCHOR`) | BlockPos | centre of the 24-block maneuvering area |
| `shake(float partial)` | float | camera shake amount for the current phase (client) |
| constants | int | `COUNTDOWN_TICKS` 100, `HOLD_TICKS` 30, `ASCENT_TICKS` 110, `DESCENT_TICKS` 150, `TOUCHDOWN_TICKS` 20, `ARRIVAL_HEIGHT` 90 |

Mapping: COUNTDOWN state → `COUNTDOWN`; LAUNCHING → `IGNITION` (first 30 ticks, clamps holding) then `LIFTOFF`;
TRANSIT → `CRUISE`; ARRIVING → `DESCENT_BURN`; LANDED → `TOUCHDOWN` for 20 ticks after a landing, else `PARKED`;
MANEUVER → `HOVER`; DESCENDING → `SETTLING`.

Screenshots of every phase (from the seat, from outside, and beside a derelict in lunar orbit):
`docs/screenshots/stage7_flight/` (`./gradlew runFlightShots`, see `docs/TESTING.md`).

### Not done / limits
- 🛠 No new model art (by request: the external asset pipeline animates against the phases above). Effects are
  particles, sound and camera only.
- 🛠 Feel (speeds, countdown length, shake) is untuned by a person playing; see `docs/NEXT_STEPS.md`.
