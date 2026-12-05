# Stage 7 — machine art direction (from the 7B model pilot)

The shared rules for turning Starhaven's machines from textured cubes into machinery, derived from the five
representative models built and checked in game first (Battery Bank, Oxygen Generator, Fusion Reactor, Wind Turbine,
Fabricator). Every later machine follows this document; `docs/STAGE7_MACHINE_MODELS.md` says *what* each machine looks
like, this says *how*. ✅ = in the pilot and checked in game, 🛠 = rule for the rest of the machines.

Tools: `tools/art/machinekit.py` (materials, face painting, slicing, packing, preview renderer) and
`tools/art/generate_machine_models.py` (the machines). Run `python3 tools/art/generate_machine_models.py`, look at
`docs/art/contact_sheet_machines_pilot.png`, then in game (`runMachinePilotShots`, see `docs/TESTING.md`).

## 1. Character: clean industrial, readable at a glance
- **Silhouette first.** A machine must be recognisable as a black shape at 8 blocks: a rack of cells, a cabinet with a
  glass column, a ring around a glowing column, a mast with a rotor, a bench with a gantry. If the silhouette is a cube
  with things painted on, it is not done. ✅
- **One hero part per machine**, the thing it *does*, given the most space and the strongest colour: the cells and
  their gauges, the electrolysis cell, the plasma column in its torus, the rotor, the print bed and gantry. Everything
  else (cabinets, pipes, bolts) supports it in neutral white and graphite. ✅
- **Real geometry, not paint**, for anything that would cast a shadow or catch a light in reality: recessed doors and
  panels, handles, switches, pipes and their bands, cable looms, coils, terminals, frames, glass, lamps, displays,
  ladders, feet. Paint (decals) is for what is flat in reality: labels, vents, seams, screen content, dial faces, tread
  plate. ✅
- **Inspiration, never copying:** the mechanical honesty of Create, the recognisable machinery of Immersive
  Engineering, the sci-fi equipment of Ad Astra, Subnautica's clean industrial design. No shape, texture or layout is
  taken from any of them. ✅

## 2. Palette and materials (one job each)
All colours are ramps in `machinekit.M` (base, lit edge, shaded edge, line, glint). A new machine adds a material only
for a new job.

| Material | Use | Notes |
|---|---|---|
| `enamel` (white e3e8eb) | casings, cabinets, cells, mast, nacelle | the dominant surface (50-70 % of a machine) |
| `enamel_shade` | recessed doors, undersides, inner panels | reads as "set back" next to enamel |
| `graphite` | frames, plinths, posts, bezels, caps, mechanics | 20-35 %; frames every machine (base + top) |
| `graphite_dark` | slots, deep recesses, gauge windows | never a whole face of a machine |
| `steel`, `steel_pipe` | bare metal: rails, rods, handles, pipes, tie rods | pipes are cylinder-shaded |
| `rubber`, `rubber_pipe` | feet, hoses, cable looms, cable carriers | matte: soft edge, no glint |
| `copper`, `copper_coil` | terminals, bus bars, coil windings | power only |
| `orange` | power/hazard: switches, handwheels, warning bands, tags | small doses (≤ 5 %) |
| `o2` blue, `water_paint` | oxygen and water pipe bands, O₂ labels | colour codes, never decoration |
| `teal` | life-support/habitat tags | small |
| `hazard` | yellow/black stripes on guards and crowns | big machines only |
| `glass`, `water` | transparent chambers, fluids | translucent (§5) |
| `screen_on/off`, `lamp_*_on/off`, `gauge_on/off` | displays, indicators, bars | emissive when on (§5) |
| `plasma`, animated strips | the energy a machine is made for | emissive, animated |

Colour coding is a contract with the player: **orange = power/danger, blue = oxygen, water-blue = water, green = OK /
charge, amber = working/attention, red = stopped/empty or aviation, cyan = information.**

## 3. Painting rules (machinekit `paint`)
- 16 texels per block everywhere (texel = model pixel). Faces are painted into their own UV islands on 64 × 64 pages
  (`textures/block/machine/<machine>_<n>.png`), so the density stays 16 px/block; identical faces share an island.
- **Bevel rule:** every face ≥ 3 × 3 gets a 1 px lit edge on its top and left and a 1 px shaded edge on its bottom and
  right (light from the top-left, as all Starhaven art). Thin strips get a lit end and a shaded end. This is what
  makes small boxes read as separate parts instead of one blob. ✅
- **Metal** adds one glint pixel near the lit corner (faces ≥ 5 px). **Rubber** gets a soft rim, no glint.
- **Pipes and cylinders** are boxes shaded across their long axis (highlight at one third, dark far edge) with a rim on
  the end caps; coil windings are ridged every pixel.
- **Glass** is a pale translucent fill with a brighter frame line and one short diagonal gloss streak.
- No noise and no random pixels: every pixel comes from a rule or a hand-placed decal.

## 4. Scale of details
- Smallest geometry: **1 px** (lamps, terminals, rungs, switch levers), ½ px only for thin plates (labels, screens and
  gauge strips standing ½ px proud of their bezel — never coplanar with another face, so nothing z-fights).
- Panels and doors are recessed or raised by **½–1 px**; frames and posts are **2 px**; pipes **2–3 px**; plinths
  **2–3 px** tall, often on **1 px rubber feet**.
- Keep **one level of detail per 2-3 px**: a 16 px cabinet face holds at most a door, a display and two small parts.
  Clutter (every face busy) is a fail; calm enamel areas are part of the look.
- A one-block machine uses the whole cube's footprint only when it is a block in the base (battery racks); appliances
  stand on a plinth inset 1 px.

## 5. Light, emissive and transparency rules
- Tint indices mark render hints (client `MachineRenderModel`, through the Fabric Rendering API — Indigo and Sodium):
  **9 = emissive** (full brightness, no shading, no AO: displays, lamps, gauge bars), **8 = translucent** (glass,
  water), **10 = both** (plasma behind glass). No colour provider is ever looked up. ✅
- **Emissive only for things that emit light**, and **only when the machine really is on**: an "off" state uses the
  dim `*_off` material for the same element (dark glass, unlit lamp). Status lamps follow state: green = OK/charged,
  amber = working, red = empty/stopped; aviation red is always on. ✅
- **Indicators show real values** from block states the server sets from the machine's real contents (charge 0-4,
  water 0-3, oxygen 0-3, lit/working), never a decoration. ✅
- Block light (`lightLevel`) stays modest and only when running; the glow comes from emissive faces, so a dark room
  shows exactly the displays and the core, not a lit cube.
- Glass chambers show something real inside (electrodes and the water level, the plasma column).

## 6. Moving parts (block entity renderers)
- Only parts that genuinely move: rotor blades, gantry and head, the plasma's pulse. Everything static is baked JSON
  (chunk mesh, no per-frame cost). ✅
- **Driven by synced state only:** speed = the turbine's real output step, pulse = the reactor's load step, the gantry
  runs only while the Fabricator works. Unpowered → still, except where mechanics say otherwise (a rotor coasts down).
- **No per-frame allocations** (`ModelDraw` writes the baked quads itself, poses are changed in place and restored),
  **culled at a distance** (`getViewDistance`: 32 for small parts, 48 for glows, 96 for rotors seen from afar), models
  fetched from the model manager (generated `ber_*.json`, registered with the model loading API).
- Cheap ambient motion uses **animated textures** (bubbles in electrolysis water, plasma swirl) and sparse client
  particles (`animateTick`), never a renderer.

## 7. Shapes, placement, multi-blocks
- Collision/selection boxes are coarse unions of the model (`collide` boxes in the generator →
  `MachineShapeData.java`), turned per facing (`MachineShapes`). Shaped machines are `noOcclusion()`. ✅
- Front = the side the player faces when placing (north in the model). Interactive faces (doors, screens, panels) on
  the front; services (power glands, water inlets, fuel hatches) on the back or sides.
- **Larger equipment = a real multi-block** (`MachineForm`, `MultiblockMachineBlock` + `MachinePartBlock`): the
  controller is the machine (same id, block entity, data, single drop); part blocks have no item and no data, collide
  as their piece, conduct power, pass on clicks and hopper input; placement needs every cell free (message names the
  blocked cell); breaking any part breaks the whole once. Clearance cells (blade sweep) must stay free to run. ✅
- Older single-block machines load as the **compact form** and are assembled once if there is free air, else kept
  compact for good (`FormKeeper`, `docs/DECISIONS.md` 72). The compact form is the whole model at a smaller scale. ✅
- Model elements stay within −16…32 px: a multi-block is modelled whole and sliced per cell; state-dependent parts are
  owned (unsliced) by the controller.

## 8. How to build a new machine (checklist)
1. Read its line in `STAGE7_MACHINE_MODELS.md`; sketch the silhouette and pick the hero part (§1).
2. Write a function in `generate_machine_models.py`: plinth/frame → body → hero part → supports (pipes, cables,
   doors) → small parts → state tags (`lit`/`unlit`, levels). Use only library materials (§2) and the detail scale (§4).
3. Add `collide` boxes; for a multi-block, cells and a `MachineForm`; add its state wiring (block state the server sets
   from real contents) and blockstate parts in `blockstates()`.
4. Add the id to `tools/art/shaped_machines.py` so older generators stop writing its cube.
5. Run the generator, read the contact sheet (off/on/dark/back), fix, then check in game: close-up from 3-4 angles, 6-8
   blocks away, off and running, daylight and a dark room, and once with Sodium + Iris + Starhaven Shaders.
6. GameTests: shape per facing, state follows contents; for multi-blocks placement, single drop, migration.

## Pilot record
What each pilot model has, the in-game checks and the self-critique are in `docs/TESTING.md` ("Stage 7B machine model
pilot") with the screenshots in `docs/screenshots/stage7_models_pilot/`.
