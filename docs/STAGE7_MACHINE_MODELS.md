# Stage 7 proposal — recognisable machine models

Today 60 tech blocks are plain textured cubes. Stage 7 gives each a shaped model built from boxes (baked JSON
models, so they render like normal blocks and work with Sodium/Iris), in Starhaven's own style: clean white panels,
coloured accents, dark mechanics, lit displays. Not copied from any other mod. Every machine keeps its "on" look
(lit screens, glowing coils); a few get a small animated part (marked ⟳). Hitboxes follow the model. Size is 1 block
unless noted.

## Power
| Machine | Look |
|---|---|
| Battery | Squat white cell on a dark base, three charge bars on the front that fill with stored energy, copper terminals on top. |
| Battery Bank | Rack of four tall cells in a frame with cable loom across the top and a charge gauge per cell. |
| Fuel Cell Generator | Box with a stack of thin plates (the cell stack) visible through a side window, fuel inlet pipe at the back, steam vent on top. |
| Geothermal Generator | Short heavy cylinder sunk into a base plate, heat-exchanger fins round the sides, glowing orange core through a slot when on. |
| Vent Generator | Low turbine housing on stilt legs with an intake funnel underneath (over the vent) and a mesh guard; bubbles hint when on. |
| Wind Turbine | Slim mast up from a base with a nacelle on top and three blades ⟳ — ✅ pilot: a 1 × 3 × 1 multi-block (foundation with inverter cabinet, mast with ladder, nacelle); blades sweep the 3 × 3 around the top two blocks, which must stay clear. |
| Updraft Turbine | Upward-facing ducted fan ⟳ in a ring cowling on a tripod; streamers on the rim. |
| Tidal Generator | Paddle drum ⟳ in an open frame with a sealed gearbox on one side. |
| Wave Generator | Buoy float on a pivot arm attached to a boxy pump housing; arm bobs ⟳ when on. |
| Geyser Tap | Steel cap with a pressure-release valve and a gauge dial, collar clamped to the ground, pipe out the side. |
| Fissure Tap | Heat-shielded probe on four legs reaching down, red-hot tip glowing, radiator fins on the top section. |
| Lightning Harvester | Tall lightning rod with coil rings (2 blocks), insulators at the base, capacitor drum below; coils flash on a strike. |
| Storm Capacitor | Fat ribbed cylinder with an arc gap between two electrodes on top, blue glow bands showing charge. |
| Gravimetric Generator | Open frame holding a suspended slowly spinning ⟳ crystal ring over a dark base plate. |
| Fusion Reactor | 2×2 ring (torus of segmented magnets) around a glowing core, coolant pipes at the corners, control panel on one face. |
| Odyssey Reactor | The ship version: tall containment column with glass mid-section showing the plasma, conduits fanning out. |

## Oxygen and life support
| Machine | Look |
|---|---|
| Oxygen Generator | Cabinet with a glass electrolysis cell (bubbles), water inlet below, O₂ outlet and blue indicator on top. |
| Oxygen Storage Tank | Upright capsule tank with end caps, band clamps and a pressure gauge; blue stripe level. |
| Large Oxygen Storage Tank | Same family, 2 blocks tall, with a ladder rung strip and two gauges. |
| Oxygen Distributor | Wall-friendly fan housing with a grille ⟳ and a manifold of three small pipes. |
| Oxygen Refill Station | Pillar with a hose reel on the side, nozzle holster and a small screen showing suit air. |
| Water Extractor | Drill-bore tube going down into the ground from a pump head with a water-level window. |
| Atmospheric Processor | Compressor box with intake louvres on top, a condenser coil on the back and a fuel outlet. |
| Life Support Core (Odyssey) | Tall column of stacked modules: water tank at the bottom, electrolyser cells, air scrubber with fans ⟳ at the top, status screen. |
| Ship Oxygen Tap / Ship Power Tap | Wall plates with a valve wheel (oxygen) or a breaker switch and cable gland (power), labelled. |

## Industry and processing
| Machine | Look |
|---|---|
| Fabricator | Workbench-sized frame with a print bed, a gantry with a tool head on rails, and a screen on the side; head lights up while crafting. |
| Fuel Refinery | Short distillation column with two side tanks, connecting pipes and a drip valve; flame glow at the base when on. |
| Arc Furnace | Squat crucible with three electrode rods coming down through the lid, glowing seam when on. |
| Regolith Processor | Hopper funnel on top feeding a grinding drum, sieve tray on the side, O₂ pipe out the back. |
| Atmospheric Collector | Tall mast with a scoop dish and a filter cartridge rack below. |
| Cryo Condenser | Frosted cylinder with spiralling coil tubes, frost particles; blue glow inside when on. |
| Deep Cryo Plant | Bigger cryostat: double-walled tank with vacuum jacket rings, compressor box beside it. |
| Methane Harvester | Floating-pump look: intake hose going down, pump head with a flare stack on top. |
| Asteroid Drill | Frame tower with a drill bit ⟳ going down through the middle and a rubble chute on the side. |
| Deep Drill | Heavy derrick: 2 blocks tall lattice frame, bit ⟳, cable drum, warning stripes. |
| Nebula Gas Collector | Wide funnel scoop facing up, gas canister racks on the sides, coloured glow in the funnel when collecting. |
| Orbital Crystallizer | Glass sphere chamber on a ring mount with a slowly turning ⟳ crystal seed inside, feed tube below. |

## Science and navigation
| Machine | Look |
|---|---|
| Research Station | Desk with a microscope arm, sample tray and angled screen. |
| Survey Scanner | Tripod with a rotating ⟳ sensor head and a small dish. |
| Deep-Space Observatory | 2 blocks tall telescope tube on an equatorial mount, dome shutters on its base housing. |
| Deep-Space Relay | Big parabolic dish on a turntable mount with a feed horn; dish turns ⟳ slowly when on. |
| Interstellar Navigation Array | Ring of antenna spikes around a central glowing star-map sphere. |
| Horizon Array | Long boom of sensor pods pointing up, with a coolant pack at the base. |
| Shipyard Console / Engineering Console / Hub Console / Project Console | Each a desk console with an angled screen and its own top detail: ship hologram (shipyard), gauges (engineering), docking diagram (hub), progress bar strip (project). |
| Life support, nav table, comms, medical (Odyssey) | Already shaped; touch up to match the family. |

## Docking and pads
| Machine | Look |
|---|---|
| Docking Port | Clamp arm with an umbilical connector and a beacon light on top; arm folds when a ship is docked. |
| Habitat Port | Round hatch ring with a wheel lock. |
| Landing pad / marking | Stay flat blocks; add raised edge lights and painted chevrons. |

## Deep-space set pieces (decor)
Broken Machinery, Dead Console, Leaking Reactor Core, Weathered Panel, Gravity Well Core: shaped broken versions of
the machines above (bent panels, open covers, sparks) so derelicts read as real wrecked equipment.

## Pilot status (7B)
✅ The representative pilot is built and checked in game: Battery Bank, Oxygen Generator, Fusion Reactor (2 × 2 × 2
multi-block), Wind Turbine (1 × 3 × 1 multi-block) and Fabricator — `tools/art/generate_machine_models.py`, rules in
`docs/STAGE7_ART_DIRECTION.md`, screenshots in `docs/screenshots/stage7_models_pilot/`, results in `docs/TESTING.md`.
✅ 2026-12-06 — replaced by the first external art delivery (batch `b01_pilot_machines`, Blockbench models by the
external artist): the five pilot machines now use the delivered models, imported by `tools/assets/integrate_b01.py`
(multi-blocks sliced per cell, compact forms, collision from each model's `collision` group), sources in
`art_src/<id>/`; moving parts drawn by `BatteryBankRenderer`, `OxygenGeneratorRenderer`, `FusionCoreRenderer`,
`WindTurbineRenderer`, `FabricatorRenderer` from synced state only (flow, lit, load, spin, working). Screenshots in
`docs/screenshots/b01_integration/`, results in `docs/TESTING.md`, tracker `docs/assets/ASSET_PROGRESS.md`; the
generated 7B pilot models stay in git history and in `tools/art/generate_machine_models.py` (which now leaves these
files alone).
✅ 2026-12-06 — batch `b02_power_storage`: the Fuel Cell Generator and the Battery use the delivered Blockbench models
(shaped, `noOcclusion`, collision from their `collision` groups), imported by `tools/assets/integrate_batch.py
b02_power_storage`; `FuelCellRenderer` (vent fan from `lit`) and `BatteryRenderer` (bus-strap pulse from `flow`).
Screenshots in `docs/screenshots/b02_integration/`, results in `docs/TESTING.md`, revision requests in
`docs/assets/batches/notes/b02_revisions.md`.
🛠 Every other machine above, following the art direction. The plan's pilot list (Fuel Refinery, Oxygen Storage Tank,
Research Station, Docking Port) was replaced by the brief's five (adding the Fusion Reactor) to cover a multi-block.

## Rules for the work
- Generated by a script in `tools/art` (models, textures, contact sheet), like all Starhaven art; original only.
- Pilot batch of 6–8 first for approval (Fabricator, Oxygen Generator, Fuel Refinery, Wind Turbine, Battery Bank,
  Oxygen Storage Tank, Research Station, Docking Port), then the rest by family.
- Keep block ids and states unchanged (models only; no saved-data change). Multi-block-tall models stay one block id
  with an overhanging model, or a clearly documented 2-block placement.
- Animated parts only where listed (⟳), drawn by a small renderer that is skipped when far away.
- Check light occlusion, hitboxes, Sodium/Iris and Starhaven Shaders; real-client screenshots of every machine on and off.
