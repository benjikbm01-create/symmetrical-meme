# Stage 2 — Spacecraft overhaul: working architecture

This is the implementation plan used while building Stage 2. Final behaviour is documented in `SPACECRAFT_DESIGN.md`,
`ARCHITECTURE.md` and `TESTING.md`.

## Two kinds of spacecraft

| | Basic rockets (Ad Astra Tier 1–4) | Crewed spacecraft (Exploration Shuttle, Industrial Freighter) |
|---|---|---|
| Entity | Ad Astra `Rocket` (Stage 1 mixins) | `SpacecraftEntity` — exterior representation only |
| Authoritative state | rocket entity / rocket item (Stage 1) | `SpacecraftRecord` in `SpacecraftRegistry` (SavedData) |
| Travel | Ad Astra launch + ascent + lander (Stage 1) | record-driven: launch from the cockpit, travel state while walking inside, automatic landing/docking |
| Interior | none | persistent plot in `starbound_frontier:spacecraft_interiors` |
| Cargo | Ad Astra's 8 slots | record container sized by hull + cargo modules |

The exterior entity of a crewed spacecraft carries only the record UUID. Fuel, cargo, power, oxygen, components,
condition, location and travel state live in the record, so the ship can be used from its interior while the exterior's
chunk is unloaded, can never be duplicated (items and entities are references), and can always be re-created at its
recorded location.

## Components

Typed slots: ENGINE, TANK, CARGO, POWER, SYSTEMS, SHIELDING, STRUCTURE (+ UNIVERSAL bays on basic rockets, preserving
Stage 1 loadouts). Every component has mass, category and a purpose; ratings: heat protection, radiation protection,
lift capacity (engines), power capacity/generation, cargo slots, fuel capacity, efficiency, wear rate.

## Compatibility

Hull slot layout, maximum structural mass, engine lift capacity vs launch gravity, required engine for crewed hulls,
engine fuel compatibility, destination environment requirements (heat shielding for Venus' surface, radiation shielding
for Mercury, landing gear or a Docking Clamp to land, a Docking Clamp to dock in orbit).

## Checkpoints

2A architecture → 2B construction → 2C fuel & navigation → 2D interiors → 2E landing & docking → 2F power, life support,
maintenance, recovery → 2G polish & verification.

## Checkpoint status (paused mid-stage at the user's request)

Compiles; the 10 Stage 1 GameTests pass. **Not yet playable for crewed ships; not yet tested in-game.**

| Area | Status |
|---|---|
| 2A architecture: `HullType` (basic T1–4, Exploration Shuttle, Industrial Freighter), `ComponentCategory` typed bays, builder-based `ComponentStats` (lift, cargo, power, solar, oxygen, heat/radiation, landing gear, fuel type, wear), 9-slot `SpacecraftLoadout` with per-component condition (Stage 1 saves still load), `SpacecraftStats`, `ShipyardRules` (bay type, rating, structural mass, orbital assembly, safe removal), `SpacecraftRecord`/`SpacecraftRegistry` SavedData with UUIDs | code complete, untested in-game |
| 2B construction: `SpacecraftEntity` exterior (record-backed, invulnerable, departure/arrival animation, solar charging), `SpacecraftItem` placement, generalized `ShipyardMenu`/`ShipyardScreen` (any ship, repair, orbital overhaul), `ShipPanelMenu`/`ShipPanelScreen` (fuel/O2 service slots, cargo, repair) | code complete; **missing**: NASA Workbench recipes for hulls, exterior models/renderer (currently `NoopRenderer` = invisible) |
| 2C navigation: `ShipContext` (rocket/record), blockers with explanations, verified-fuel route suggestions, distance/duration, `Launch` packet, `ShipTravel` (launch → transit → dock/land/divert), new `NavigationScreen` | code complete, untested |
| 2D interiors: dimension JSON, `Interiors` (board/exit/plots/restrictions/life support via Ad Astra oxygen event), `InteriorBuilder` layouts, fixture blocks | code complete; **missing**: block models/textures/blockstates, `spacecraft_prohibited` tag |
| 2E docking: `DockingClampBlock`/BE (charge + oxygen resupply), `DockRegistry`, depot refuel of crewed ships | **missing**: depot targeting `SpacecraftEntity`, clamp model/texture/recipe |
| 2F survival | life support + power + wear + minor repair + overhaul coded; **missing**: field guide screen, first-join guide, recipes for all new items |
| 2G polish | **not started**: textures/models for ~20 new things, lang keys for all new text, recipes, tests (GameTests + world self-test for crewed flow), docs, JAR |

Next steps when resuming: recipes + lang + textures/models (so the build is playable), depot → crewed refuel, then a
world self-test for: place shuttle → fit at console → refuel → board → set course → launch → transit inside → dock →
exit → cargo persistence → restart persistence.
