# Progress

Version **0.1.0-stage1** — first playable build. ✅ = implemented and exercised by a test in `TESTING.md`;
🛠 = planned, not in the game.

## Checkpoints
| | Checkpoint | State |
|---|---|---|
| A | Archive Starbound Frontier, clean repo, new Fabric foundation | ✅ |
| B | Visual direction, Fabricator, equipment, habitat components | ✅ |
| C | Skylark shuttle, fuel, navigation, Moon dimension, launch/landing/return | ✅ |
| D | Oxygen, power, habitat modules, airlock, breathable interiors | ✅ |
| E | Integrated loop: recipes, scanning, guidance, persistence | ✅ |
| F | Testing, JAR, documentation | ✅ |

## Content (all obtainable in survival)
**Blocks**: Fabricator (crafting table recipe) · Solar Panel · Battery · Power Cable · Fuel Refinery · Oxygen Generator ·
Lunar Regolith · Lunar Basalt · Lunar Rock · Ilmenite Ore · Lunar Ice. Habitat hull/floor/glass/light/port and airlock
doors are placed only by the Habitat Builder (no items, no drops).

**Items**: PDA (given on first join, also fabricable) · Scanner · Habitat Builder · Spacesuit (4 pieces) · Oxygen Tank ·
High-Capacity Oxygen Tank (after scanning ilmenite) · Circuit Board · Structural Panel (iron, or titanium after
ilmenite) · Fuel Canister · Raw Ilmenite · Titanium Ingot · Lunar Ice Crystal · Rocket Engine · Fuel Tank · Cockpit
Module · Landing Gear · Skylark Kit · Emergency Recovery Beacon (iron + ender pearl, or lunar version after ice).

**Entity**: Skylark shuttle (cockpit seat, 18-slot cargo hold, 1,000 fuel).

## Features
- ✅ Oxygen: suit 45 s, tanks 90 s / 180 s, drained suit-first, refilled in Earth air, the cockpit and pressurised
  habitats; vacuum damage without a suit or air; warnings at 30 s and 10 s; HUD bar with seconds and air source.
- ✅ Moon gravity 0.165 (jump/fall via vanilla attributes), removed again on Earth.
- ✅ Fabricator: 24 blueprints in 6 categories, ingredients shown have/missing, discovery-locked blueprints explained.
- ✅ Scanner (hold right-click 1.5 s) and PDA (Guide, Database, Blueprints, Planets, Status tabs).
- ✅ Power: contact grids, solar (Moon ×1.5), batteries, status line on every power block.
- ✅ Fuel Refinery: coal / charcoal / lunar ice → canisters (100 fuel each).
- ✅ Skylark: kit assembly, boarding, fuel slot, cargo, cockpit screen with destination, cost, fuel after, return
  warning; automatic launch → transit overlay → descent → landing; landing pads remembered; one copy at all times.
- ✅ Moon: dimension with craters, maria/highlands, ores, crater ice, black sky with stars, sun and Earth.
- ✅ Habitat: Room, Corridor, Airlock, Observation Dome; live preview (green/red + reason); port snapping;
  deconstruct with full refund; breach detection + repair; airlock cycling (3 s) and venting; per-module air capacity.
- ✅ Oxygen Generator: fills the habitat it stands in, or a tank placed in its slot.
- ✅ Guidance: 20 first-time hint cards, kept in the PDA.
- ✅ Recovery: Emergency Recovery Beacon (5 s channel → Earth spawn, shuttle stays put).
- ✅ Persistence: player progress, shuttle (fuel, cargo, pads), habitats (modules, links, oxygen), machines.

## Known limitations
- Sounds are vanilla placeholders; no music.
- Moon craters follow a fixed layout, identical in every world (not seeded).
- No camera shake or countdown on launch.
- The Moon shares Earth's day/night cycle (solar panels stop at night; batteries carry you through).
- Only one shuttle class and one destination (the Moon).
