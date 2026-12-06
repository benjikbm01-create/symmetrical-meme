# Stage 7 planetary materials — ids, where they come from, what they are for

Workstream **7C** (Stage 7 §23). Every specialised material of the five star systems, with its **id** (a contract: never
renamed), how it is **acquired**, its **recurring uses** (counted by the GameTest
`PlanetaryGameTests.everyPlanetaryMaterialHasRecurringUses`, which writes `build/gametest/material-uses.txt` and fails
if any listed material has fewer than two distinct uses), and whether it is **intended for 7D equipment** (tools,
vanilla-style weapons, armour). 7C does not design equipment: the "7D" column only says which materials the equipment
workstream can build around and what their character is. "7F hook" marks materials 7F (wildlife, farming, cooking,
potions) may use as ingredients. ✅ = implemented; **7C** = added by this workstream.

Raw ores that only smelt into their ingot (`raw_iridium`, `raw_rhenium`, `raw_ferrite`, `raw_infernite`) are not listed
separately: their uses are the ingot's.

## Metals and minerals

| id | acquired | recurring uses (distinct products) | 7D | notes |
|---|---|---|---|---|
| `titanium_ingot` | smelt `raw_ilmenite` (Moon) | 76: nearly every machine, suit module, vehicle and ship part; Comms Array, Genome Archive; **7C** Orbital Collector, Cryogenic Core | ✅ light, strong, corrosion-proof: the everyday space metal | the backbone material |
| `raw_ilmenite` | Moon `ilmenite_ore`; Regolith Processor (every 8th load); **7C** ilmenite outcrops and lava-tube walls | titanium; fusion pellets (helium-3) ×2 | — | |
| `helium3_cell` **7C** | Orbital Collector in lunar orbit (2 min) or Halcyon orbit (1 min); some orbital wrecks | Fusion Fuel Pellet, Cryo Fusion Pellet, Cryogenic Core | — | new; uncommon; stack 64 |
| `iridium_ingot` | belt `iridium_ore` (Asteroid Drill → raw iridium) | 14: Arc Furnace → conductive alloy, Cryo Condenser, Geyser Tap, Jovian Energy Cell, drives, sub hull, Comms Array, Gravitational Observatory | ✅ very hard and dense: heavy tools, top-tier armour plates | the belt's reason |
| `rhenium_ingot` | Vulkar `rhenium_ore`; **7C** lava-rift walls | 5: rocket engines, Radiant Heat Shield, thermal shielding, Fusion Drive, flagship drive | ✅ refractory: heat-proof tools and armour | |
| `ferrite_ingot` | Ferrus ferrite ore / Deep Drill (raw ferrite); **7C** Obsidian-orbit Collector | 7: Deep Drill, ferrite plating, structural panels, Fusion Reactor, Storm Capacitor, two projects | ✅ magnetic, heavy, blast-proof: heavy armour, shields | |
| `infernite_ingot` | Infernum infernite ore | 7: Fissure Tap, thermal nozzle, Fusion Reactor, thermal shielding, Fusion Drive, Fuel Recycler, Propulsion Lab | ✅ fire-proof, hot-working: fire resistance | |
| `raw_hematite` | Mars `hematite_ore`; **7C** hematite beds | iron (smelting); **7C** red dye (red ochre) | — | `hematite_concretion` is a research sample (Martian Geology) |
| `impact_glass` | Mercury (block, mined); **7C** melt sheets, hollows caverns | Arc Furnace → Photovoltaic Wafer; Gravitational Observatory | — | |
| `sulfur` | Venus `sulfur_crust`; Atmospheric Collector on Venus; **7C** Jupiter-orbit Collector, Venus fumaroles | pressure ceramic, Propulsion Lab; **7C** Sulfur Concrete, gunpowder | — | 7F hook (gunpowder → splash potions) |
| `vent_minerals` | Europa `vent_sulfide_ore` (vent fields) | sub sonar, Genome Archive; **7C** fertiliser (4 bone meal) | — | 7F hook (fertiliser) |

## Crystals and exotic matter

| id | acquired | recurring uses | 7D | notes |
|---|---|---|---|---|
| `photonic_crystal` | Orbital Crystallizer (anorthosite, any orbit, zero-g) | 15: advanced panels, observatory, relay, Horizon Array, drives, scanners, surveys, Comms Array | ✅ optics (scopes, lenses) | |
| `aether_crystal` | Aetheris aether crystal ore | 7: advanced panels, energy cells, drives, Comms Array, two route surveys | ✅ light, wind-bound: flight/fall-related equipment | |
| `cryo_crystal` | Glacius `rime_crystal`; **7C** Glacius crystal caverns, Nyx-orbit Collector (3 min) | 5: cryo fusion pellets, Deep Cryo Plant, insulation, thermal lining | ✅ frost | |
| `plume_crystal` | Enceladus site terminal; **7C** `plume_crystal_cluster` (round geysers, in sea pockets; by hand) | Suit Life Support; **7C** Cryogenic Core | — | research: Cryogenics |
| `graviton_shard` | Umbra `graviton_crystal`; **7C** graviton vaults | gravimeter, Gravimetric Generator, graviton lattice | ✅ gravity effects (fall, knockback) | |
| `graviton_lattice` | Fabricator (graviton shards) | Ion Drive, Fuel Recycler, two projects | ✅ | |
| `fulgurite_shard` | Tempest fulgurite | arc coil, storm cell, fulgurite block | ✅ charged/shock (vanilla-style; no energy guns) | |
| `storm_cell` | Fabricator (fulgurite + energy cell) | Storm Capacitor, Battery Bank, Comms Array | ✅ stored charge | |
| `windglass_shard` | Zephyria windglass | Fold Drive, rocket engines, glider, glass | ✅ light glass: visors | |
| `abyssal_nodule` | Neridia abyssal nodules (deep sea) | energy cells, Tidal Generator, Fusion Drive | ✅ pressure-proof | |
| `nebular_gas` | Nebula Gas Collector (Ember Nebula only) | energy cells, plasma superconductors, two drives, the Erebus survey | — | |
| `lunar_ice_crystal` | lunar/polar/asteroid/ring ice; **7C** Saturn- and Elysian-orbit Collector | Fuel Refinery (fuel), fusion pellets | — | |

## Processed parts

| id | acquired | recurring uses | 7D | notes |
|---|---|---|---|---|
| `conductive_alloy` | Arc Furnace (iridium) | 8: energy cells, arc coils, Fissure Tap, hangar, hub, superconductors | — | |
| `superconductor` | Cryo Condenser (cold worlds; ×2 at an Enceladus geyser), Deep Cryo Plant, plasma recipe | 21 | — | |
| `cryogenic_core` | Deep Cryo Plant (Glacius); **7C** Fabricator: 2 helium-3 *or* 2 plume crystals + 2 superconductors + 2 titanium | Fusion Reactor, cryo Interstellar Drive, Gravitational Observatory | — | the home-system route (research: Cryogenics) |
| `photovoltaic_wafer` | Arc Furnace (impact glass) | advanced panels, energy cells, Gravitational Observatory | — | |
| `pressure_ceramic` / `ceramic_composite` | Fabricator (sulfur) / crafting (Mars ferric clay) | 7 / 13 | ✅ ceramic armour inserts | |
| `advanced_polymer` | Atmospheric Collector (Venus, Titan) | 4 | — | |
| `thermal_nozzle` | Fabricator (infernite + ceramic) | rocket engines, Fuel Recycler, Propulsion Lab | — | |
| `lumicap_gel`, `photophore_extract`, `biolens` | Noctis (crafting) | 6 / 2 / 3 | ✅ biolens: night vision optics | 7F hooks (glow, night vision) |
| `salvaged_components` | wrecks and sites; **7C** Earth-orbit and Graveyard Collector, orbital wrecks | 7: circuit boards, iron, energy cells, station kits, shielding, engines, fuel pods | — | |

## New blocks (7C)

| id | acquired | use |
|---|---|---|
| `orbital_collector` | Fabricator (3 titanium, 2 structural panels, 2 circuit boards, 4 copper; Orbital Construction) | a station's catch: each orbit its own (`PLANETARY_PURPOSES.md`) |
| `plume_crystal_cluster` | Enceladus, natural only (geyser frost, sea pockets) | breaks into a Plume Crystal (by hand; silk touch keeps it); light 6 |
| `sulfur_concrete` | crafting: 2 sulfur + 6 regolith (tag `starhaven:regolith`: lunar, Martian, Mercurian, Venusian, Umbran regolith, Mars dust, Titan pebbles) → 8 | building block, blast resistance 9 (stone 6), no water or kiln |

## Vanilla recipes added (7C)
`sulfur_concrete`, `gunpowder_from_sulfur` (2 sulfur + coal/charcoal → 2), `bone_meal_from_vent_minerals` (1 → 4),
`red_dye_from_raw_hematite` (1 → 2). Fabricator: `orbital_collector`, `fusion_fuel_pellet_helium3`,
`cryo_fusion_pellet_helium3`, `cryogenic_core_helium3`, `cryogenic_core_plume`. Tooltips of sulfur, vent minerals and
plume crystals name the new uses.

## Not done (honest)
- No equipment was designed (7D's work); the "7D" column is a suggestion of character only.
- Potion and food uses are hooks for 7F, not implemented.
- Helium-3 is the only new material; everything else reuses the existing families.
