# Planetary specialization

Goal: every celestial body keeps a **permanent** reason to be visited, built on and supplied — not just "mine the new
ore, build the next rocket, never return". Each body gets three kinds of value:

1. **A material only it supplies** (Ad Astra's existing ores and fluids).
2. **An environmental advantage** that makes certain *processes* best (or only possible) there: low gravity, strong
   sunlight, thick atmosphere, extreme cold, vacuum/zero-g.
3. **A recurring demand** that never ends: fuel, maintenance parts, consumables. Materials from early planets are inputs
   to late-game items, and fuel logistics depend on gravity wells.

Legend: ✅ implemented in Stage 1 · 🛠 designed, planned for a later stage. Everything 🛠 is a design commitment, not a
claim that it exists.

---

## The physics that ties it together (✅ Stage 1)

The delta-v model (see `SPACECRAFT_DESIGN.md`) makes *where you launch from* matter:

| Body | Ascent Δv (km/s) | Atmosphere | Consequence |
|---|---|---|---|
| Earth | 9.0 | 1.0 | Expensive to leave. Everything shipped off Earth pays the deepest well in Sol. |
| Moon | 1.8 | 0 | Cheapest launch in Sol → natural exporter of fuel and bulk materials to orbit. |
| Mars | 3.8 | 0.1 | Moderate; thin air barely helps landing. |
| Venus | 11.0 | 3.0 | Cheap to land (aerobraking), brutal to leave → you want to *make fuel there*. |
| Mercury | 3.0 | 0 | Airless: every landing is fully powered. |
| Glacio | 3.6 | 0.8 | Another star system: needs an interstellar-capable spacecraft. |
| Any orbit/station | 0 | — | No ascent leg: **stations are the cheapest place to depart from**. |

Measured in the Stage 1 tests: a fitted Tier 2 (10 t) burns **3,450 mB** from Earth's surface to the Moon but only
**978 mB** from an Earth-orbit station with a vacuum engine. Tier 2 cannot do Earth → Mars → Earth (4,319 + 2,961 mB)
on its 6,000 mB tank, but Earth orbit → Mars costs 2,294 mB.

---

## Earth — the biosphere and the industrial cradle

| | |
|---|---|
| Unique supply (Ad Astra) | Oil wells (finite structures in oceans) → **standard rocket fuel** via the Fuel Refinery; all vanilla biology (crops, wood, mobs, water, sand/glass). |
| Advantage | Breathable air and normal gravity: the cheapest place to *build* large machines. |
| ✅ Stage 1 role | Steel/iron-plate manufacturing for the Fuel Depot, Shipyard Console, Auxiliary Fuel Tank and Emergency Beacon. Standard fuel production. |
| 🛠 Permanent role | **Biological materials**: bio-polymer seals and life-support filters (habitats and suits consume them), food and water exports for off-world crews' *own* bases, organic fibres. The only source of farmable organics in Sol → every base keeps importing from Earth. |
| Recurring demand | Fuel to climb out of 9 km/s; strongly motivates an **Earth-orbit depot**. |

## Moon — the launch pad of Sol

| | |
|---|---|
| Unique supply (Ad Astra) | **Desh**, **ice shards**, cheese; iron. |
| Advantage | 1.8 km/s ascent and no atmosphere. |
| ✅ Stage 1 role | Desh → Heavy-Lift Booster, Lattice Truss Frame node plates, and Ad Astra's Earth-orbit station recipe. Ice shards → **cryo fuel** (Ad Astra Cryo Freezer) — the efficient fuel (x1.6 in our model) — and the Vacuum Engine / Orbital Cryotank recipes. |
| 🛠 Permanent role | **Fuel export hub**: lunar cryo fuel is cheap to lift to orbital depots; a lunar fuel farm stays useful forever because every interplanetary trip starts by refuelling in orbit. **Low-g fabrication**: regolith-sintered structural panels for stations (lighter → lower spacecraft mass); planned Helium-3 regolith extraction for late-game fusion reactors. |
| Recurring demand | Ice for cryo fuel; desh for station expansion. |

## Mars — heavy metallurgy

| | |
|---|---|
| Unique supply (Ad Astra) | **Ostrum**, diamonds, ice shards, iron. |
| Advantage | Abundant metal ore bodies, moderate gravity, cold. |
| ✅ Stage 1 role | Ostrum → Vacuum-Optimised Engine (bell and cooling), Lattice Truss gussets, Orbital Cryotank liner. |
| 🛠 Permanent role | **Large-scale metal processing**: high-throughput smelting/rolling lines whose cold environment boosts cooling-limited machines; specialised construction materials (ostrum composites) required for long-range hulls. Martian ice → water for nearby bases. |
| Recurring demand | Ostrum consumed by engine overhauls (planned component wear). |

## Venus — atmospheric chemistry

| | |
|---|---|
| Unique supply (Ad Astra) | **Calorite**, gold, diamonds, coal. Thick, hot atmosphere. |
| Advantage | Dense atmosphere: cheap aerobraking in (descent ~1.7 km/s), 11 km/s ascent out. |
| ✅ Stage 1 role | Calorite → Orbital Cryotank (heat/cold-resistant shell). Heavy-Lift Booster is the engine for leaving Venus (−30 % ascent Δv). |
| 🛠 Permanent role | **Atmospheric extraction**: gas collectors pull CO₂/sulfur compounds straight from the air → industrial gases, acids (circuit etching), carbon fibre. Because leaving Venus is so expensive, a Venus base wants its **own fuel synthesis** — a self-sustaining chemical colony that exports high-value, low-mass products. |
| Recurring demand | Fuel produced on site; calorite for heat shields (planned). |

## Mercury — the solar furnace

| | |
|---|---|
| Unique supply (Ad Astra) | Iron; **the strongest sunlight in Sol** (Ad Astra solar panels: 64 on the surface, 72 in orbit vs 16 on Earth). |
| Advantage | 4x Earth's solar output, extreme day-side heat, airless. |
| ✅ Stage 1 role | Honest status: only Ad Astra's solar advantage. No Stage 1 recipe requires Mercury. |
| 🛠 Permanent role | **Energy-intensive manufacturing**: heliostat furnaces and photovoltaic wafer fabs that only reach operating temperature/energy there → **advanced electronics** (navigation computers, reactor controllers) and heat-tempered alloys. Mercury becomes the electronics supplier for the whole network. |
| Recurring demand | Electronics for every new spacecraft computer and station module. |

## Glacio (Proxima Centauri) — the cryogenic frontier

| | |
|---|---|
| Unique supply (Ad Astra) | Ice, coal, copper, iron, lapis; breathable but cold. |
| Advantage | Another star system; abundant ice and a mild atmosphere — a self-sufficient colony site. |
| ✅ Stage 1 role | Destination that *requires* engineering: unreachable from Earth's surface (19,613 mB on a 10,000 mB Tier 4 tank) but reachable from orbit with a Vacuum-Optimised Engine and cryo fuel (7,824 mB). |
| 🛠 Permanent role | **Cryogenics and superconductors** (only stable in Glacio's cold), lapis-based optics for interstellar navigation, industrial cooling. The gateway for later systems. |
| Recurring demand | Superconductors for interstellar drives and reactors. |

## Orbits and stations — zero-g industry and logistics

| | |
|---|---|
| Advantage | No ascent leg; vacuum; zero gravity; best solar (Ad Astra orbital solar power 24–72). |
| ✅ Stage 1 role | **Orbital assembly**: the Shipyard Console can only fit/remove orbital-class components (Vacuum-Optimised Engine, Orbital Cryotank, Lattice Truss Frame) in an orbital dimension. **Orbital fuel depots**: cheapest departure point; depots there are listed by navigation as known supplies. |
| 🛠 Permanent role | Docking bays, major repairs, zero-g crystal growth (navigation crystals), telescopes that reveal new destinations, orbital solar farms. Different stations specialise (Earth orbit = logistics; Mercury orbit = power; Venus orbit = depot for the gravity-well-trapped Venus colony). |

---

## Dependency graph

```mermaid
flowchart LR
  subgraph Earth
    OIL[Oil wells] --> FUEL[Standard fuel]
    STEEL[Steel / iron plates]
    BIO[(Biological materials 🛠)]
  end
  subgraph Moon
    DESH[Desh]
    ICE_M[Ice shards] --> CRYO[Cryo fuel]
  end
  subgraph Mars
    OSTRUM[Ostrum]
    ICE_R[Ice shards] --> CRYO
  end
  subgraph Venus
    CAL[Calorite]
    GAS[(Atmospheric gases 🛠)]
  end
  subgraph Mercury
    SUN[Max solar power] --> ELEC[(Electronics 🛠)]
  end
  subgraph Glacio
    COLD[Extreme cold] --> SC[(Superconductors 🛠)]
  end
  subgraph Orbit
    ZG[Zero-g assembly]
    DEPOT[Orbital depot]
  end

  STEEL --> FD[Fuel Depot ✅] & SC_CON[Shipyard Console ✅] & AUX[Auxiliary Tank ✅] & BEACON[Recovery Beacon ✅]
  DESH --> HL[Heavy-Lift Booster ✅] & TRUSS[Lattice Truss ✅]
  OSTRUM --> VAC[Vacuum Engine ✅] & TRUSS & CT[Orbital Cryotank ✅]
  ICE_M --> VAC & CT
  CAL --> CT
  VAC & CT & TRUSS --> ZG
  FUEL & CRYO --> FD --> DEPOT
  ELEC -.-> NAV[(Navigation computers 🛠)]
  GAS -.-> CHEM[(Chemical processing 🛠)]
  SC -.-> DRIVE[(Interstellar drive 🛠)]
  BIO -.-> LS[(Life support 🛠)]
```

## Rules for future content

- A new material must feed **at least two** downstream uses, at least one of which is a recurring consumable or a
  non-rocket item (machines, habitats, stations).
- A new planet must offer an environmental *process* advantage, not only an ore.
- Late-game recipes keep consuming early-planet materials (Earth organics, Moon desh/ice, Mars ostrum) in volume.
