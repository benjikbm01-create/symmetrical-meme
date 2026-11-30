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
