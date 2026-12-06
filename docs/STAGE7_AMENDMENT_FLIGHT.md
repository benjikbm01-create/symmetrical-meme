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
🛠 In progress (workstream 7K-flight).
