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
- Moon: desh and ice shards. Ice shards become **cryo fuel** (x1.6 efficiency in our model) only in Ad Astra's Cryo
  Freezer, which is crafted from ostrum plates — so cryo fuel arrives in the interplanetary age (Mars), not here.
- 🛠 Stage 3 plan (not implemented): the Cryogenic Liquefier (desh) liquefies electrolysed hydrogen + oxygen into cryo
  fuel on the Moon, cheapest in the Moon's and orbits' cold (×0.25 energy). The Moon and orbits, not Glacio, are the
  cold sites.
- Earth-orbit station (Ad Astra recipe needs desh) → first **orbital depot**: departing from orbit saves the 9 km/s
  Earth ascent.
- ✅ **Heavy-Lift Booster** (desh) — for heavy hulls leaving deep wells.

## 3. Interplanetary age (Mars, Venus, Mercury)
- Tier 2 → Mars (ostrum, ice). Ostrum unlocks Ad Astra's Cryo Freezer: the first **cryo fuel**. Tier 3 → Venus
  (calorite) and Mercury (sunlight).
- ✅ **Orbital assembly** begins: the Shipyard Console in orbit installs orbital-class parts:
  **Vacuum-Optimised Engine** (ostrum + ice), **Lattice Truss Frame** (desh + ostrum), **Orbital Cryotank** (calorite +
  ostrum + ice).
- Journeys now need planning: Earth ⇄ Mars is not possible on one Tier 2 tank of standard fuel; depots on Mars or in
  Earth orbit become necessary. (On cryo fuel the round trip fits: ≈ 4,550 mB of 6,000.)
- 🛠 Planetary bases: Venus atmospheric chemistry (acid → etched circuit boards), Mercury solar foundry (etrium), Martian carbon chemistry (methane, graphite, polymer).

## 4. Advanced engineering age
- 🛠 Data-driven components with wear and maintenance; cargo modules; science modules (planet scanning).
- 🛠 Station modules: docking bays, orbital labs, telescopes revealing new destinations.
- 🛠 Local automation (Ad Astra pipes/cables + our machines) inside each base only.

## 5. Interstellar age
- Tier 4 + ✅ Vacuum engine + cryo fuel + departure from orbit = Glacio (7,824 mB of 10,000).
- 🛠 Interstellar drive module (superconductors annealed in the cold of the Moon or orbit — Glacio's −20 °C is only
  marginal — + Mercury etrium + Moon Helium-3).

## 6. Deep space age
- 🛠 New hand-designed systems (alien forests, ocean worlds, volcanic moons) each with a process advantage.
- 🛠 Large stations, specialised factories, interstellar fuel logistics.

## Gating summary

| Capability | Requires | Why it stays relevant |
|---|---|---|
| Any flight | filed course + fuel | fuel is always consumed per Δv |
| Mars round trip | refuelling infrastructure, or cryo fuel | standard fuel 7,280 mB vs 6,000 mB tank (cryo ≈ 4,550 mB) |
| Cryo fuel | ostrum (Cryo Freezer, Mars); 🛠 Stage 3: desh (Cryogenic Liquefier, Moon) | needed by the Cryogenic Engine and the Glacio route |
| Cheap departures | an orbital station + depot | no ascent leg |
| Orbital-class parts | Shipyard Console **in orbit** + energy | 20,000 E per operation |
| Interstellar | orbital departure + vacuum engine + cryo fuel | 19,613 mB from the ground |
