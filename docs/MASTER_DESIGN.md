# Starhaven — master design

Legend: ✅ implemented · 🛠 planned. This file states the vision and the Stage 1 design; `PROGRESS.md` says what is
actually built and tested.

## Vision
A lone astronaut's open-ended space survival adventure inspired by Subnautica's atmosphere. Start in an ordinary
Overworld, build a fabricator, a spacesuit and a spacecraft, land on the Moon, survive on limited oxygen, scan what you
find, and build a bright, pressurised habitat that feels like home. Later: orbital stations, more planets, more systems.
No story, no ending, no boss. Technology supports the adventure; it is never a factory simulator.

Pillars (in priority order): intuitive gameplay · atmospheric exploration · satisfying habitat building · meaningful
spacecraft progression · challenging but understandable survival · planetary discovery · orbital stations · science.

## Stage 1 — the first playable loop
Earth survival → **Fabricator** → spacesuit + oxygen tanks + scanner + habitat builder → **Fuel Refinery** (coal →
rocket fuel, powered by solar panels) → **Skylark shuttle** (assembled from fabricated parts) → cockpit navigation →
launch, transit and automatic landing on the **Moon** → explore on suit oxygen, scan, mine titanium (ilmenite) and
lunar ice → build a small **habitat** (room, corridor, airlock, observation dome) with **solar power, a battery and an
oxygen generator** → breathe inside, refill tanks → refuel (lunar ice → fuel) → fly home → save/reload.

### Systems
| System | Design (Stage 1) |
|---|---|
| Oxygen | Spacesuit (4 pieces) has a 45 s built-in supply; Oxygen Tanks in your inventory add 90 s each (High-Capacity 180 s). Breathable places (Earth, a pressurised habitat, the shuttle cockpit) refill them. HUD bar with seconds; warnings at 30 s and 10 s; vacuum without a suit or with empty tanks damages you, with a message saying why. |
| Fabricator | One block, categories (Tools, Equipment, Electronics, Habitat, Survival, Spacecraft). Lists every recipe with ingredients you have/miss, a description and unlock conditions; crafts straight from your inventory. |
| Scanner & PDA | Hold right-click on a block/creature for ~1.5 s to scan. Discoveries fill the PDA (also: survival guide, blueprints, planets, navigation). A few discoveries unlock optional better recipes. |
| Power | Solar panels (sunlight × planet factor), batteries, consumers. Everything that touches forms one grid (habitat hulls and power cables conduct). Every power block shows generation / use / storage. |
| Habitat | Habitat Builder tool: pick a module, see a live preview (green/red with the reason), snap to ports, place; sneak-use to deconstruct for a full refund. Modules: Room, Corridor, Airlock, Observation Dome. Pressurised when intact, airlock not open on both sides, and the habitat has oxygen. |
| Spacecraft | Skylark shuttle: cockpit seat, cargo hold (18), fuel tank (1,000), landing legs, engine plumes. Cockpit screen: destinations with fuel cost, return warning, Launch. Launch → ascent → transit overlay → automatic descent and landing. |
| Fuel | Fuel Refinery: coal/charcoal (Earth) or lunar ice (Moon) + power → Fuel Canisters (100 each). Earth → Moon 600, Moon → Earth 300. |
| Moon | Own dimension: craters, maria (dark basalt plains) and highlands, black starry sky with Earth, 1/6 gravity (high jumps, soft falls), vacuum. Resources: regolith (→ glass), ilmenite (→ titanium), lunar ice (crater floors; → fuel and oxygen). |
| Guidance | Context hints the first time something matters (first iron, entering vacuum, low oxygen, holding the builder…), shown on screen and kept in the PDA. |
| Recovery | Emergency Recovery Beacon returns you home if stranded; lunar ice makes return fuel; the shuttle never disappears. |

## Later stages (🛠, not started)
Orbital stations, more spacecraft classes and upgrade slots, walkable ship interiors, new planets and systems, food and
water, temperature/radiation, more habitat modules (greenhouse, lab, bedroom, vehicle bay), original music.
