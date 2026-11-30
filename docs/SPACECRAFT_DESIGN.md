# Spacecraft design

Legend: ✅ implemented (Stage 1 or Stage 2, as marked) · 🛠 planned.

## 1. What a spacecraft is (✅)

A spacecraft is an **Ad Astra rocket** (Tier 1–4) extended with:

- a **hull class** derived from the Ad Astra tier (environment rating, mass, base tank, module bays);
- a **loadout**: one engine mount + up to four module bays, filled with component items;
- a **name** (rename the rocket item in an anvil; it carries over to the entity and back);
- a **flight plan** (filed course) while it sits on a pad.

The state is stored on the rocket *entity* (NBT + synced data) while deployed and on the rocket *item*
(`starbound_frontier:spacecraft_loadout` data component + Ad Astra's fluid component + custom name) while carried or
inside a lander. Exactly one copy exists at a time, so nothing can be duplicated by travel, landing, pickup or restarts.

### Hull classes

| Hull | Ad Astra rating (destinations) | Dry mass | Base tank | Module bays |
|---|---|---|---|---|
| Tier 1 | Earth, Moon (+ orbits) | 6 t | 4,000 mB | 1 |
| Tier 2 | + Mars | 9 t | 6,000 mB | 2 |
| Tier 3 | + Venus, Mercury | 13 t | 8,000 mB | 3 |
| Tier 4 | + Glacio (interstellar) | 18 t | 10,000 mB | 4 |

Light hulls stay useful: an empty Tier 1 is the cheapest Earth↔Moon shuttle in the game (2,070 + 1,125 mB round trip),
because every tonne costs fuel on every burn.

### Components (Stage 1 catalogue)

| Component | Slot | Mass | Effect | Install | Min hull | Materials (planet) |
|---|---|---|---|---|---|---|
| Stock chemical engine | engine | — | vac ×1.00, atm ×1.00 | built in | 1 | — |
| Vacuum-Optimised Engine | engine | +1.0 t | vac ×1.35, **atm ×0.70** | **orbital** | 2 | ostrum (Mars), ice (Moon/Mars) |
| Heavy-Lift Booster | engine | +2.5 t | vac ×0.90, atm ×1.05, **ascent Δv −30 %** | ground | 2 | desh (Moon) |
| Auxiliary Fuel Tank | module | +1.0 t | +2,500 mB | ground | 1 | steel, iron (Earth) |
| Orbital Cryotank | module | +3.0 t | +6,000 mB | **orbital** | 3 | calorite (Venus), ostrum, ice |
| Lattice Truss Frame | module | — | hull mass −15 % | **orbital** | 2 | desh + ostrum |

Every component is a trade-off (verified by `travelModelLimitsRange`):
- the Vacuum engine is the best way to leave a *station* or cross interplanetary space, but worse than stock when
  climbing out of an atmosphere;
- the Heavy-Lift Booster makes the Venus ascent ~19 % cheaper (2,971 vs 3,673 mB on a Tier 3) but makes vacuum
  transfers ~32 % more expensive (3,962 vs 2,991 mB);
- tanks add range *and* mass; the Lattice Truss saves mass but occupies a bay that could hold a tank.

## 2. The fuel model (✅)

### Delta-v legs
A trip from site A to site B is split into legs (km/s):

| Leg | When | Value |
|---|---|---|
| Ascent | departing from a surface | `body.ascent × engine.ascentMultiplier` |
| Transfer | always (0 within one body) | moons add `parent_transfer`; between planets of a system `2.5 + 8 × |r₁ − r₂|` (AU); between systems `1.5 + 30 + 1.5` |
| Descent | landing on a surface | `body.ascent × (1 − aerobrake)`, `aerobrake = min(0.85, 0.7 × atmosphere)` |
| Docking | arriving in orbit / at a station | 0.3 |

Body numbers live in data: `data/starbound_frontier/starbound/celestial_bodies/*.json` (planets added by other Ad Astra
addons get synthesised values from their gravity, so navigation never breaks).

### Fuel
```
fuel (mB) = ⌈ 25 × total mass (t) × Σ(leg Δv / leg efficiency) / fuel density ⌉
total mass = hull dry mass (after structure modifiers) + component masses + cargo
cargo      = 0.4 t per full stack in the 8-slot hold (partial stacks pro rata)
leg efficiency: vacuum legs use the engine's vacuum efficiency; ascent/descent blend between vacuum and atmospheric
                efficiency by the body's atmosphere density
fuel density: ad_astra:fuel 1.0 · ad_astra:cryo_fuel 1.6 · other #ad_astra:fuel (diesel…) 0.85
```

### Representative journeys (from the test logs)

| Spacecraft | Journey | Fuel | Tank | Verdict |
|---|---|---|---|---|
| T1 stock, empty | Earth → Moon | 2,070 | 4,000 | ✅ one-way, return 1,125 fits |
| T1 stock, full hold | Earth ↔ Moon | 4,899 | 4,000 | ❌ refuel on the Moon |
| T2 stock, standard fuel | Earth → Mars → Earth | 4,319 + 2,961 | 6,000 | ❌ refuel on Mars (or add a tank) |
| T2 stock, cryo fuel (🛠 Stage 3 lunar/Martian production) | Earth → Mars → Earth | ≈ 2,700 + 1,851 | 6,000 | ✅ cryo fuel is the range upgrade industry buys |
| T2 stock | Earth orbit → Mars | 2,294 | 6,000 | ✅ station departure ≈ half the cost |
| T2 + aux tank | Earth surface → Earth-orbit station | 2,325 | 8,500 | ✅ |
| T2 + aux + vacuum | Station → Moon | 978 | 8,500 | ✅ |
| T4 stock | Earth surface → Glacio | 19,613 | 10,000 | ❌ impossible |
| T4 + vacuum, cryo fuel | Earth orbit → Glacio | 7,824 | 10,000 | ✅ needs orbital refit + cryo fuel |

### Launch rules
- Survival pilots must **file a course** in the Navigation Computer (`N`, or the *Navigation* button on Ad Astra's rocket
  screen). Without one, ignition is refused with a hint.
- Ignition (Ad Astra's countdown, triggered by holding SPACE or by a powered launch pad) burns **exactly** the course's
  cost, recomputed at ignition from the current cargo, loadout and fuel grade. With insufficient fuel the launch is
  refused (Ad Astra's "not enough fuel" message).
- A course can be filed before the tank is full (the UI says how much is missing) — plan first, then refuel.
- One-way expeditions are legal: the UI warns when the return trip is not covered by fuel aboard + known depots.

### Recovery
- Remaining fuel always travels with the spacecraft (lander → rocket item → redeployed rocket).
- **Emergency Recovery Beacon** (steel, redstone, ender pearl, copper): 5-second channel, returns *only the pilot* to
  their Overworld respawn point, exhausted (Weakness II, Slowness II, Hunger). The spacecraft and cargo stay behind.
- Fuel can be produced at the destination with Ad Astra machines (ice → cryo fuel in the Cryo Freezer, which needs
  ostrum from Mars to build; 🛠 Stage 3 adds the lunar Cryogenic Liquefier).

## 3. Travel sequence (✅)

1. Board the rocket on a launch pad. 2. Open the Navigation Computer. 3. Pick a destination: system map, Δv legs,
fuel cost, fuel after arrival, return cost & feasibility, known depots there, environment (gravity/temperature/air),
the body's industrial roles. 4. *Set Course*. 5. Hold SPACE: Ad Astra's countdown and ascent. 6. Above the atmosphere
the **travel state** runs (3–20 s depending on transfer Δv, 30 s interstellar) with a progress bar. 7. Arrival:
surface → Ad Astra lander near your last landing site there; owned station → docks directly; "orbit" → Ad Astra's
station screen limited to that orbit (dock at or construct a station).

## 4. Stage 2 overview: three spacecraft families (✅ Stage 2)

| | Basic rockets | Exploration Shuttle | Industrial Freighter |
|---|---|---|---|
| Built at | Ad Astra NASA Workbench (Ad Astra recipes) | NASA Workbench: nose cone, glass canopy, **desh** blocks, desh tanks, fins, engine frame | NASA Workbench: nose cone, steel + **ostrum** blocks, ostrum tanks, fins, engine frame |
| Rating (destinations) | Tier 1–4 | Tier 3 (Moon, Mars, Venus, Mercury) | Tier 2 (Moon, Mars) |
| Dry mass / max mass | 6–18 t / 14–36 t | 10 t / 26 t | 18 t / 70 t |
| Base tank / hold / battery | 4,000–10,000 mB / 8 / — | 5,000 mB / 9 / 12,000 E | 9,000 mB / 18 / 16,000 E |
| Bays | engine + 1–4 universal | ENGINE, TANK×2, CARGO, POWER, SYSTEMS×2, SHIELDING, STRUCTURE | ENGINE, TANK×2, CARGO×3, POWER, SYSTEMS, STRUCTURE |
| Engine | built-in stock engine | none; must fit one | none; must fit one |
| Flight | Stage 1 (ride, countdown, Ad Astra lander) | cockpit launch, walkable travel state, automatic landing/docking | same |
| Interior | — | 7×5×13 cabin | 9×6×17 hold-ship |
| Exterior | Ad Astra rocket | sleek lander: canopy, swept wings, twin engines, 4 legs | tall boxy hauler: cab, side cargo pods, 4-engine base, 4 legs |

Each fills its own niche because mass always costs fuel: a light Tier 1 is still the cheapest Earth↔Moon hop; the
shuttle is the only crewed ship that can reach the inner planets (single shielding bay: heat shield **or** radiation
shielding, so a Venus ship and a Mercury ship are different builds); the freighter carries 30–54 cargo slots but
needs a Heavy-Lift engine to leave Earth loaded and burns far more fuel (Earth→Moon: shuttle 3,413 mB cryo vs freighter
6,914 mB standard fuel, from the self-test).

## 5. Identity, authority and duplication safety (✅ Stage 2)

- A crewed ship is a **`SpacecraftRecord`** in the `starbound_frontier_spacecraft` SavedData: UUID, owner, name, hull,
  loadout + per-component condition, fuel type and amount, energy, oxygen, cargo hold (up to 54 slots), interior plot
  index, location (`LANDED` / `DOCKED` / `IN_TRANSIT`, dimension, position, yaw, clamp), flight plan and transit state.
- The **exterior entity** (`SpacecraftEntity`) stores only the record id. It is invulnerable and cannot be picked up;
  every second while parked it checks it is the record's current exterior and removes itself otherwise. Lost exteriors
  are re-created from the record (`ShipExterior.ensure`), once the chunk's entities are loaded and after searching the
  arrival column, so a ship is never shown twice.
- The **hull item** is consumed on placement; there is no way back to an item, so the record is the only copy.
- Interior plots are never reused (index counter persisted, and recomputed from records on load).

## 6. Components and compatibility (✅ Stage 2)

| Component | Bay | Mass | Effect | Install | Min rating | Crewed only | Wear |
|---|---|---|---|---|---|---|---|
| Vacuum-Optimised Engine | ENGINE | 1.0 t | vac ×1.35, atm ×0.70, lift 14 t | orbital | 2 | | 40/launch |
| Heavy-Lift Booster | ENGINE | 2.5 t | vac ×0.90, atm ×1.05, ascent −30 %, lift 80 t | ground | 2 | | 50/launch |
| Cryogenic Engine | ENGINE | 1.5 t | vac ×1.20, atm ×1.00, lift 36 t, **Cryo Fuel only** | ground | 2 | | 35/launch |
| (stock engine of basic rockets) | ENGINE | — | ×1.00, lift 30 t | built in | 1 | | 30/launch |
| Auxiliary Fuel Tank | TANK | 1.0 t | +2,500 mB | ground | 1 | | |
| Orbital Cryotank | TANK | 3.0 t | +6,000 mB | orbital | 3 | | |
| Cargo Module | CARGO | 1.5 t | +12 cargo slots | ground | 1 | ✓ | |
| Battery Bank | POWER | 0.8 t | +30,000 E | ground | 1 | ✓ | |
| Solar Array | POWER | 0.6 t | +4,000 E, 20 E/s in daylight while parked, scaled by the planet's sunlight (Earth 16 = ×1, Mercury 64 = ×4, Venus 8 = ×0.5) | ground | 1 | ✓ | |
| Guidance Computer | SYSTEMS | 0.3 t | transfer Δv −12 %, 1,500 E per launch | ground | 1 | | 10/launch |
| Life Support Module | SYSTEMS | 1.2 t | 12,000 mB cabin oxygen store | ground | 1 | ✓ | |
| Ablative Heat Shield | SHIELDING | 1.5 t | heat protection 1 (Venus surface), aerobraking ×1.6 | ground | 2 | | 60/atmospheric landing |
| Radiation Shielding | SHIELDING | 2.5 t | radiation protection 1 (Mercury surface) | ground | 2 | | |
| Lattice Truss Frame | STRUCTURE | — | hull mass −15 % | orbital | 2 | | |
| Landing Gear | STRUCTURE | 0.8 t | land on open ground without a clamp | ground | 1 | ✓ | 15/atmospheric landing |

Basic rockets' universal bays accept TANK, SYSTEMS, SHIELDING and STRUCTURE parts that are not crewed-only (Stage 1
loadouts keep working). Rules checked at the Shipyard Console (`ShipyardRules`) and again by navigation:

- bay category and crewed-only; hull **rating** vs component minimum; **orbital assembly** for orbital-class parts;
- **structural mass**: dry mass after the change must not exceed the hull maximum; at launch total mass (incl. cargo)
  must not exceed it either;
- **lift**: total mass must not exceed the engine's lift scaled by the departure body's gravity (`lift × 9.807 / g`);
- **fuel compatibility**: the Cryogenic Engine refuses any fuel but Cryo Fuel; mixing grades in one tank is impossible;
- **power**: a crewed launch needs 500 E + 1,500 E per Guidance Computer;
- **environment**: Venus' surface needs heat protection, Mercury's radiation protection; landing on a surface needs
  landing gear unless you dock at one of your clamps;
- **safe removal**: a tank cannot be removed while the remaining capacity can't hold the fuel aboard; a cargo module
  only with its slots empty; a life-support module only if the oxygen still fits;
- every operation costs console energy (5,000 E ground, 20,000 E orbital).

## 7. Condition, maintenance and repair (✅ Stage 2)

Every component has a condition (0–100 %). Engines (including the stock engine) wear on every launch; heat shields and
landing gear wear on atmospheric landings. Below 50 % an engine loses up to 20 % efficiency; at 0 % it fails (no
launch) and a failed heat shield or landing gear stops protecting. Repairs: a **Spare Parts Kit** restores +25 % to the
most-worn component (ship hatch panel, cockpit terminal or shipyard console); an **orbital overhaul** at an orbital
Shipyard Console (40,000 E + 2 kits) restores everything. A new component installs at 100 %; a used component taken out of a ship keeps its condition on the item (shown in its
tooltip), so refitting never repairs it. A basic hull's stock engine remembers its own wear while another engine is fitted.

## 8. Crewed flight (✅ Stage 2)

1. Place the hull on a Docking Clamp or flat open ground (the item is consumed; the record is created).
2. Fit it at a Shipyard Console within 9 blocks; refuel from a Fuel Depot within 7 blocks (same level) or with Fuel
   Canisters in the hatch panel (sneak + right-click the hull); a Docking Clamp charges 600 E/s and supplies 100 mB/s
   of oxygen from its own buffers.
3. Right-click the hull to board. The interior is built once, on first boarding, in its own plot.
4. Use the cockpit **Navigation Console**: destinations are surfaces (needs landing gear) and your Docking Clamps
   (planet surfaces or orbital clamps). Blockers explain exactly why a destination is impossible; warnings flag
   unverified fuel, low condition, missing life support. **Launch** burns exactly the shown cost, applies wear, frees
   the clamp and plays the departure.
5. **Travel state**: 15–50 s (`300 + 90 × Δv` ticks), progress in the action bar. The airlock is sealed; crew walk
   around, use beds, crafting table, lockers and terminals.
6. Arrival: docks on the target clamp, or lands on open ground near the previous landing position on that body
   (spiral search). If the clamp is gone/occupied or no landing spot exists, the ship **diverts back** to where it left.
7. Step out through the airlock next to the hull (the side with solid footing; at a void orbital clamp, onto the clamp).

Course changes and launches are only accepted from inside the ship's own interior. Hulls can only be registered on a
planet, moon or orbit dimension. Bunks set your respawn point aboard.

## 9. Interiors (✅ Stage 2)

Dimension `starbound_frontier:spacecraft_interiors` (void, fixed time, beds work). Plot `n` is at x = n × 1024, y = 64,
so no two interiors can touch. Only loaded while somebody is inside; nothing is force-loaded. The hull shell is
unbreakable. Rooms: cockpit with navigation console and windows; bunks; crafting table; equipment locker (chest);
two ship terminals (cargo/fuel/oxygen panel); life-support unit (status); airlock hatch. Building restrictions: blocks in
`#starbound_frontier:spacecraft_prohibited` (Ad Astra machines, launch pads, our depot/console/clamp, extra chests,
barrels, shulker boxes, hoppers, droppers, crafters, ender chests, decorated pots) cannot be placed; furnaces and
crafting stay allowed.

## 10. Power and life support (✅ Stage 2)

Interior air is decided through Ad Astra's own oxygen event: breathable only while a Life Support Module is fitted,
the ship has oxygen, and its battery holds more than one launch reserve. Each occupant uses 2 mB O2 and 4 E per second.
While parked, life support never draws the launch reserve, so a crew can always fly to a clamp to recharge; in flight it
may use everything (the crew cannot leave anyway). Ships are delivered with
a charged battery. Space suits work as usual.

## 11. Docking and landing infrastructure (✅ Stage 2)

**Docking Clamp** (block): the landing pad / station port for crewed ships. One ship per clamp; listed in navigation as
a destination for its owner (any dimension, including orbit dimensions and Ad Astra stations); energy (60,000 E) and
oxygen (16,000 mB) buffers fed by cables/pipes; charges the docked ship. Breaking a clamp under a docked ship leaves the
ship landed in place.

## 12. Recovery (✅ Stage 2)

- Stranded without fuel: carry **Fuel Canisters** (4,000 mB) to the ship and empty them in the hatch panel.
- Stranded without power: life support keeps the launch reserve; dock at a clamp to recharge; Solar Arrays recharge
  while parked in daylight.
- Lost exterior: re-created from the record when you leave the interior or approach the ship.
- Impossible arrival: the ship returns to its departure point instead of being lost.
- The pilot can always use the **Emergency Recovery Beacon** (Stage 1) to return home without the ship.

## 13. Future work (🛠)

- 🛠 Data-driven components (`data/*/starbound/components/*.json`).
- 🛠 More hull families (long-range explorer, interstellar ship) and station-based shipyards for them.
- 🛠 Crewed ships docking at Ad Astra stations without a clamp, and orbital "parking" without a station.
- 🛠 Multi-stop route execution (navigation already suggests refuelling stops through known depots only).
