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
