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
**978 mB** from an Earth-orbit station with a vacuum engine. On standard fuel Tier 2 cannot do Earth → Mars → Earth
(4,319 + 2,961 mB) on its 6,000 mB tank, but Earth orbit → Mars costs 2,294 mB. On cryo fuel (density 1.6) the same
round trip is ≈ 2,700 + 1,851 mB and fits; cryo fuel needs Ad Astra's Cryo Freezer, which is built from ostrum (Mars),
until the 🛠 Stage 3 Cryogenic Liquefier makes it on the Moon (`STAGE3_PLAN.md` §6).

---

## Earth — the biosphere and the industrial cradle

| | |
|---|---|
| Unique supply (Ad Astra) | Oil wells (finite structures in oceans) → **standard rocket fuel** via the Fuel Refinery; all vanilla biology (crops, wood, mobs, water, sand/glass). |
| Advantage | Breathable air and normal gravity: the cheapest place to *build* large machines. |
| ✅ Stage 1 role | Steel/iron-plate manufacturing for the Fuel Depot, Shipyard Console, Auxiliary Fuel Tank and Emergency Beacon. Standard fuel production. |
| 🛠 Permanent role | **Biological materials**: bio-polymer seals and life-support filters (habitats and suits consume them), food exports for off-world crews' *own* bases, organic fibres. The only source of farmable organics in Sol → every base keeps importing from Earth. |
| Recurring demand | Fuel to climb out of 9 km/s; strongly motivates an **Earth-orbit depot**. |

## Moon — the launch pad of Sol

| | |
|---|---|
| Unique supply (Ad Astra) | **Desh**, **ice shards**, cheese; iron. |
| Advantage | 1.8 km/s ascent and no atmosphere. |
| ✅ Stage 1 role | Desh → Heavy-Lift Booster, Lattice Truss Frame node plates, and Ad Astra's Earth-orbit station recipe. Ice shards → the Vacuum Engine / Orbital Cryotank recipes, and → **cryo fuel** (the efficient fuel, x1.6 in our model) in Ad Astra's Cryo Freezer — but the freezer is crafted from ostrum plates, so cryo fuel needs a visit to Mars first. |
| 🛠 Permanent role (Stage 3 plan, not implemented) | **Cryogenics and fuel export hub**: the Moon (−173 °C) is the coldest surface in Sol after the orbits (−270 °C); the planned Cryogenic Liquefier (desh) makes cryo fuel there from electrolysed hydrogen and oxygen at a quarter of Earth's energy cost, the first cryo fuel without ostrum. Lunar cryo is cheap to lift to orbital depots (Moon orbit = lunar fuel staging). Superconductor annealing (≤ −20 °C) and vacuum deposition also work here. **Low-g fabrication**: regolith-sintered tiles; planned Helium-3 regolith extraction for late-game fusion reactors (Stage 4). |
| Recurring demand | Ice for cryo fuel; desh for station expansion. |

## Mars — heavy metallurgy

| | |
|---|---|
| Unique supply (Ad Astra) | **Ostrum**, diamonds, ice shards, iron. |
| Advantage | Abundant metal ore bodies, moderate gravity, cold. |
| ✅ Stage 1 role | Ostrum → Vacuum-Optimised Engine (bell and cooling), Lattice Truss gussets, Orbital Cryotank liner. |
| 🛠 Permanent role | **Large-scale metal processing**: high-throughput smelting/rolling lines whose cold environment boosts cooling-limited machines; specialised construction materials (ostrum composites) required for long-range hulls. Martian CO₂ → methane, graphite and polymer (🛠 Stage 3 chemical plant). |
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
| 🛠 Permanent role | **Energy-intensive manufacturing**: heliostat furnaces and photovoltaic wafer fabs that only reach operating temperature/energy there → **etrium** (🛠 Stage 3 Solar Furnace: only Mercury's sun reaches its heat threshold), photovoltaic cells and heat-tempered alloys. Mercury becomes the etrium supplier for capacitors and efficiency upgrades; etched circuit boards come from Venus' acid. |
| Recurring demand | Electronics for every new spacecraft computer and station module. |

## Glacio (Proxima Centauri) — the breathable colony

| | |
|---|---|
| Unique supply (Ad Astra) | Ice, coal, copper, iron, lapis, amethyst geodes, permafrost (Glacio-only); breathable. |
| Advantage | Another star system; a breathable atmosphere at −20 °C — the mildest of the cold bodies (the Moon is −173 °C, Mars −65 °C, orbits −270 °C), so *not* the place for cryogenics. A self-sufficient colony site. |
| ✅ Stage 1 role | Destination that *requires* engineering: unreachable from Earth's surface (19,613 mB on a 10,000 mB Tier 4 tank) but reachable from orbit with a Vacuum-Optimised Engine and cryo fuel (7,824 mB). |
| 🛠 Permanent role (Stage 3 plan, not implemented) | **Self-sufficient colony**: the only world outside Earth where a base runs without suits or imports — native coal and copper, clathrate methane from permafrost (return-trip fuel), and the whole zero-g-crystal/superconductor chain available locally (its −20 °C just passes the ≤ −20 °C annealing gate; crystals grow in Glacio orbit). Lapis-based optics for interstellar navigation; the gateway for later systems. |
| Recurring demand | Return-trip fuel made at Proxima; superconductors for interstellar drives (Stage 4). |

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
    ICE_M[Ice shards]
    COLD[Deep cold -173 °C] -.-> CRL[(Cryogenic Liquefier 🛠)]
  end
  subgraph Mars
    OSTRUM[Ostrum] --> FREEZER[Cryo Freezer, ostrum-built]
    ICE_R[Ice shards]
  end
  ICE_M & ICE_R --> FREEZER --> CRYO[Cryo fuel]
  CRL -.-> CRYO
  subgraph Venus
    CAL[Calorite]
    GAS[(Atmospheric gases 🛠)]
  end
  subgraph Mercury
    SUN[Max solar power] --> ELEC[(Electronics 🛠)]
  end
  subgraph Glacio
    PERMA[Permafrost] -.-> CH4[(Clathrate methane 🛠)]
  end
  COLD -.-> SC[(Superconductors 🛠)]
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
