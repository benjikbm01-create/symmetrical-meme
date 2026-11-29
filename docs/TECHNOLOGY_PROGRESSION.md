# Technology progression

Progression comes from **material dependencies, environments and infrastructure**, never from research timers.
Ad Astra's rocket tiers remain the backbone (they gate which destinations a hull is certified for); Starbound Frontier
adds what you need *around* the rocket to actually use it well.

Legend: ✅ Stage 1 · 🛠 planned.

## 1. Industrial age (Earth)
- Ad Astra basics: steel (Etrionic Blast Furnace / alloying), plates (Compressor), coal generator, solar panels,
  cables and pipes, Oil → Fuel Refinery → **standard fuel**.
- ✅ **Fuel Depot** (steel plates, steel tanks, bucket, fluid pipe duct) — 64,000 mB store, auto-refuels rockets
  within 4.5 blocks, accepts pipes/buckets, comparator output, redstone to hold.
- ✅ **Shipyard Console** (glass, redstone, comparator, steel plates, steel block) — ground-class refits.
- ✅ **Auxiliary Fuel Tank** — the first upgrade: Tier 1 range 4,000 → 6,500 mB.
- ✅ **Emergency Recovery Beacon** — insurance before the first flight.

## 2. Early space age (Earth, Moon, Earth orbit)
- Tier 1 rocket (Ad Astra) + space suit. First flight: Earth → Moon (2,070 mB of 4,000).
- Moon: desh and ice. Ad Astra Cryo Freezer turns ice into **cryo fuel** (x1.6 efficiency in our model).
- Earth-orbit station (Ad Astra recipe needs desh) → first **orbital depot**: departing from orbit saves the 9 km/s
  Earth ascent.
- ✅ **Heavy-Lift Booster** (desh) — for heavy hulls leaving deep wells.

## 3. Interplanetary age (Mars, Venus, Mercury)
- Tier 2 → Mars (ostrum, ice). Tier 3 → Venus (calorite) and Mercury (sunlight).
- ✅ **Orbital assembly** begins: the Shipyard Console in orbit installs orbital-class parts:
  **Vacuum-Optimised Engine** (ostrum + ice), **Lattice Truss Frame** (desh + ostrum), **Orbital Cryotank** (calorite +
  ostrum + ice).
- Journeys now need planning: Earth ⇄ Mars is not possible on one Tier 2 tank; depots on Mars or in Earth orbit become
  necessary.
- 🛠 Planetary bases with life support consumables (Earth organics), Venus atmospheric chemistry, Mercury electronics.

## 4. Advanced engineering age
- 🛠 Data-driven components with wear and maintenance; cargo modules; science modules (planet scanning).
- 🛠 Station modules: docking bays, orbital labs, telescopes revealing new destinations.
- 🛠 Local automation (Ad Astra pipes/cables + our machines) inside each base only.

## 5. Interstellar age
- Tier 4 + ✅ Vacuum engine + cryo fuel + departure from orbit = Glacio (7,824 mB of 10,000).
- 🛠 Interstellar drive module (Glacio superconductors + Mercury electronics + Moon Helium-3).

## 6. Deep space age
- 🛠 New hand-designed systems (alien forests, ocean worlds, volcanic moons) each with a process advantage.
- 🛠 Large stations, specialised factories, interstellar fuel logistics.

## Gating summary

| Capability | Requires | Why it stays relevant |
|---|---|---|
| Any flight | filed course + fuel | fuel is always consumed per Δv |
| Mars round trip | refuelling infrastructure | 7,280 mB vs 6,000 mB tank |
| Cheap departures | an orbital station + depot | no ascent leg |
| Orbital-class parts | Shipyard Console **in orbit** + energy | 20,000 E per operation |
| Interstellar | orbital departure + vacuum engine + cryo fuel | 19,613 mB from the ground |
