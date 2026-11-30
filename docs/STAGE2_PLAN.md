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

## Checkpoint status

All checkpoints 2A–2G are complete and verified (see `PROGRESS.md` Stage 2 table and `TESTING.md`). The earlier
mid-stage pause (commit 578f464) is superseded.
