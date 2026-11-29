# Spacecraft design

Legend: ✅ implemented in Stage 1 · 🛠 planned.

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
| T2 stock | Earth → Mars → Earth | 4,319 + 2,961 | 6,000 | ❌ refuel on Mars (or add a tank) |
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
- Fuel can be produced at the destination with Ad Astra machines (ice → cryo fuel works on the Moon, Mars and Glacio).

## 3. Travel sequence (✅)

1. Board the rocket on a launch pad. 2. Open the Navigation Computer. 3. Pick a destination: system map, Δv legs,
fuel cost, fuel after arrival, return cost & feasibility, known depots there, environment (gravity/temperature/air),
the body's industrial roles. 4. *Set Course*. 5. Hold SPACE: Ad Astra's countdown and ascent. 6. Above the atmosphere
the **travel state** runs (3–20 s depending on transfer Δv, 30 s interstellar) with a progress bar. 7. Arrival:
surface → Ad Astra lander near your last landing site there; owned station → docks directly; "orbit" → Ad Astra's
station screen limited to that orbit (dock at or construct a station).

## 4. Architecture recommendation for later stages

**Keep Ad Astra's rocket entity as the "exterior" and launch vehicle; add the bigger ship categories as *hull
variants* plus interiors, not as new free-flying entities.**

- 🛠 **Spacecraft categories** as hull classes with distinct bay layouts and mass/capacity curves:
  *Exploration shuttle* (light, few bays, cheap landings), *Cargo spacecraft* (heavy, cargo modules that enlarge the
  hold, poor Δv), *Long-range explorer* (many tank bays, science modules), *Interstellar ship* (requires an interstellar
  drive module and orbital-only departure). Older classes stay optimal for their niche because mass always costs fuel.
- 🛠 **Component data in datapacks.** Move `SpacecraftComponents` to `data/*/starbound/components/*.json` (slot, mass,
  capacity, efficiencies, install class, power draw, heat/radiation ratings), keeping items as thin carriers.
- 🛠 **Component condition.** Store wear on the loadout (switch the loadout list from `Item` to small records);
  maintenance at shipyards consumes planet-specific parts.
- 🛠 **Walkable interiors.** One persistent void dimension `starbound_frontier:ship_interiors`; each ship gets a fixed
  128×128 plot keyed by a ship UUID stored in the loadout component. The interior never moves: "travel" only changes the
  ship's authoritative location record; entering/leaving teleports between the exterior hatch and the interior airlock.
  No moving block structures, no cross-dimension chunk loading (the plot is only loaded while someone is inside).
  Industrial machines are denied in interiors by a block tag.
- 🛠 **Fleet registry** (SavedData) mapping ship UUID → current location/state, needed once ships have interiors.
