## Machines A — animations

> Part file (workstream ASSETS-MACHINES-A). Each machine is classified, its process is described in a line or two, and every moving/changing part is given with group names, pivot (block px, north-facing model; multiblocks in whole-machine px), axis, movement, timing, looping, what turns it on/off and the exact gameplay state behind it, including whether that state reaches the client today and what sync is needed.

## Classes

| Class | Meaning |
|---|---|
| `static` | no moving or changing parts at all |
| `continuous` | always moving/glowing while the block exists (no gameplay state) |
| `powered` | changes with power/charge/run state (glows, hums) but nothing is being processed |
| `processing` | moves while the machine is actively working on something (`lit`/`working` = true) |
| `interaction` | reacts to a player (screen open, button, click) |
| `level` | shows a stored amount (energy, oxygen, water, fuel) as discrete visible steps |
| `environment` | driven by the world around it (wind, eruptions, storms, tides) |

## How state reaches the client (from the code)

- **Block-state properties sync automatically** (`lit`, `working`, `charge` 0–4, `level` 0–4, `water`/`oxygen` 0–3, `assembled`, `facing`). Any animation keyed to them needs no new networking.
- **Block-entity update tags** (sent on change): `EnvironmentGeneratorBlockEntity.spin` 0–15 (wind turbine only), `FusionReactorBlockEntity.load` 0–8, `AutoMachine` `On` plus per-machine extras (crop harvester `Preview`; excavator `Size`, `Preview`, `Layer`).
- **On branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged) only:** `BatteryBlockEntity.flow` (+1 charging / −1 discharging / 0) — available after integration.
- **Not synced today** (menu-only or server-only): ProcessMachine progress, generator output (except wind `spin`), stored energy (except the `charge` step), geyser surge, lightning strikes, galley cooking progress, crop-harvest events and scan cursor, sorting-hub face modes, storage-vault open/sort, ship-tap switches, Odyssey reactor / life-support state. Animations that need these say so in the *sync* column; the sync is our job.
- Geyser eruptions are computable on the client: `GeyserVentBlock.phase(gameTime, ventPos) < 60` (3 s of every 400-tick cycle).
- Timing rules: speeds in °/tick (20 ticks = 1 s). Spin-up/coast use exponential easing toward the target speed. Animated textures use `.mcmeta` `frametime` in ticks.

## Power generation

### starhaven:solar_panel

**Solar Panel** — class: `static`. Process: Every tick it adds sunlight-dependent energy to its grid; no inventory, no state change visible today.

Static: no moving or changing parts.

### starhaven:advanced_solar_panel

**Advanced Solar Panel** — class: `static`. Process: Same as the Solar Panel with ×2 output.

Static: no moving or changing parts.

### starhaven:fuel_cell_generator

**Fuel Cell Generator** — class: `processing`. Process: Starts when generation does not cover demand or batteries are < 90 %; consumes the canister in slot 0 over 200 ticks; `lit` = burning.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| cell glow | `state_lit (baked)` | — | — | emissive | on/off | — | no | lit=true | lit=false | block state `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| exhaust fan | `anim_fan` | (8, 15, 8) — centre of the vent stack | y | rotate | 18°/tick when lit | ease in ~1 s, coast ~2 s | yes | lit=true | lit=false | block state `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:vent_generator

**Hydrothermal Vent Generator** — class: `environment`. Process: Every 20 ticks counts vents in reach and sets its output; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| impeller | `anim_impeller` | (8, 9, 8) | y | rotate | target 6 + 1.2·step °/tick (step 0–15 of output) | ease toward target, factor 0.04/tick (as the wind rotor) | yes | lit=true | lit=false (coasts to 0) | block state `lit` (synced); output step **not synced** | add an output step 0–15 to the block-entity update tag (as `spin` for the Wind Turbine); until then a fixed speed while lit | new (we write the BER / mapping) |

### starhaven:geothermal_generator

**Geothermal Generator** — class: `powered`. Process: Every 20 ticks counts lava below and sets output; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| core heat | `state_lit: core slot face` | — | — | uv (animated texture) | 16×16 px × 8 frames, frametime 3 (slow lava shimmer) | — | yes | lit=true | lit=false (dark slot) | block state `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:wind_turbine

**Wind Turbine** — class: `environment`. Process: Every 20 ticks computes output from wind; `lit` = output > 0; rotor speed step `spin` 0–15 = round(√output·2) is synced to clients.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| rotor | `anim_hub`, `anim_blade ×3` | (8, 41, 1) in whole-tower px (nacelle nose); compact: (8, 13.67, 5.67) | z (rotor plane faces north) | rotate | target = spin × 1.6 °/tick (spin 0–15 → 0–24 °/tick ≈ 0–1.2 rev/s); renderer eases speed toward target by factor 0.04/tick | spin-up and coast-down both by the ease (≈1–2 s); still when spin = 0 | yes | spin > 0 | spin = 0 (coasts down) | BE field `EnvironmentGenerator.spin` (synced via `getUpdateTag`, sent on change) | none (synced already) | exists on main: WindTurbineRenderer (main) |

### starhaven:wind_turbine_part

**Wind Turbine (part cells)** — class: `static`. Process: Placed and removed by the controller; state `part` = 1 (mast) or 2 (nacelle), `facing` = the controller's.

Static: no moving or changing parts (delivered with its parent — see the parent machine).

### starhaven:geyser_tap

**Geyser Tap** — class: `environment`, `level`. Process: Each eruption (3 s of every 400-tick vent cycle) adds 200 E/tick to the surge (max 40,000); output = min(surge, 30·vents + surge/400); `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gauge needle | `anim_needle` | gauge centre on the front face (e.g. (8, 9, -0.5)) | z | rotate | angle −120°…+120° ∝ surge/40,000; ease 0.1/tick | — | no | always | — | surge (BE field) — **not synced** | add a surge step 0–15 to the update tag, sent on change | new (we write the BER / mapping) |
| eruption kick | `anim_valve` | valve stem base | y | rotate + translate y +1 px | a 20-tick shudder (handwheel jitters ±10°, cap lifts 1 px) during each eruption | — | no | GeyserVentBlock.phase(gameTime, ventPos) < 60 for a vent below (deterministic: the client can compute it, no sync needed) | phase ≥ 60 | game time + vent position (client-computable) | none (synced already) | new (we write the BER / mapping) |

### starhaven:tidal_generator

**Tidal Generator** — class: `environment`. Process: Every 20 ticks computes tide strength from the day time and the world; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| paddle drum | `anim_drum` | (8, 8, 8) | x | rotate | ∝ tide output, max ≈ 8 °/tick; direction flips with flood/ebb | ease 0.03/tick | yes | lit=true | lit=false (coasts) | `lit` synced; tide phase is derived from day time (client can compute the same formula); output strength **not synced** | optional output step 0–15 in the update tag | new (we write the BER / mapping) |

### starhaven:updraft_turbine

**Updraft Turbine** — class: `environment`. Process: Every 20 ticks checks the drop and sky and sets output; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fan | `anim_fan` | (8, 8, 8) | y | rotate | ∝ output, max ≈ 20 °/tick | ease 0.04/tick | yes | lit=true | lit=false (coasts) | `lit` synced; output **not synced** | output step 0–15 in the update tag (as the wind turbine) | new (we write the BER / mapping) |
| streamers | `anim_streamers` | each streamer root | x/z | rotate ±15° flutter | period 12 ticks, random phase per streamer | — | yes | lit=true | hang still | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:wave_generator

**Wave Generator** — class: `environment`. Process: Every 20 ticks checks fetch and sets output (rising and falling with the sets); `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| bob | `anim_arm`, `anim_ram` | arm hinge, e.g. (8, 6, 9) | x | rotate ±8° (ram follows: translate along its axis) | sine, period 80–120 ticks, amplitude ∝ output | — | yes | lit=true | lit=false (settles level over 2 s) | `lit` synced; output **not synced** (amplitude fixed until synced) | output step 0–15 in the update tag | new (we write the BER / mapping) |

### starhaven:lightning_harvester

**Lightning Harvester** — class: `level`, `interaction`. Process: Each strike adds 100,000 E (cap 300,000); machines draw from it like a battery and it passes charge into other batteries at ≤ 2,000 E/t; `lit` = stored > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charge bands | `charge_0..charge_4 (baked layers)` | — | — | visibility | step | — | no | stored charge level | — | stored (BE) — **not synced**; only `lit` exists | add a `charge` 0–4 block state as Battery does (our job) | new (we write the BER / mapping) |
| strike flash | `anim_coils (emissive overlay)` | — | — | emissive flash | 10 ticks bright, fade over 10 | — | no | a strike captured | after 20 ticks | strike event — **not synced** (server particles only) | send a block event (`level.blockEvent`) on capture | new (we write the BER / mapping) |

### starhaven:fissure_tap

**Fissure Tap** — class: `powered`. Process: Every 20 ticks counts fissures; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| heat pulse | `state_lit: tip + fins` | — | — | uv (animated texture) | 8 frames, frametime 4 | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:gravimetric_generator

**Gravimetric Generator** — class: `powered`. Process: Every 20 ticks checks the well zone; `lit` = output > 0.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| ring | `anim_ring` | (8, 8, 8) | y (ring also tilted 22.5° on x, wobbling ±5°) | rotate | 3 °/tick | ease in 2 s, coast 4 s | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:fusion_reactor

**Fusion Reactor** — class: `powered`, `processing`. Process: Each tick makes what the grid used last tick + battery room − other generators, ≤ 800 E/t, burning Fusion Fuel / Cryo Fusion Pellets from slot 0; needs ≥ 2 of the 6 sides of the 2×2×2 footprint touching water or `#starhaven:fusion_coolant`. Status off/no_coolant/no_fuel/standby/running; `lit` = running; `load` 1–8 synced.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| plasma pulse | `anim_core` | — | — | emissive brightness (additive) | k = 0.16 + 0.03·load + 0.2·pulse, pulse = 0.5 + 0.5·sin(t·(0.12 + 0.035·load)), t in ticks (≈ 1.9–3.2 s period) | — | yes | lit=true (running) | lit=false: not drawn; the column shows the dark electrode | block state `lit` + BE `load` 0–8 (synced via update tag on change) | none (synced already) | exists on main: FusionCoreRenderer (main) |
| confinement rings | `anim_ring_lower`, `anim_ring_upper (+ ring lamps)` | (16, 16.5, 16) and (16, 23, 16) whole-machine px | y | rotate (upper ring −1.35× the lower: counter-rotating) | target 1.2 + 0.45·load °/tick when lit, 0 when off; ease 0.03/tick up, 0.012/tick coast | spin-up ≈ 2 s, coast ≈ 5 s | yes | lit=true | lit=false (coast to stop; lamps off) | `lit` + `load` (synced) | none (synced already) | available after integration (branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged)) |
| plasma swirl | `state_lit column faces` | — | — | uv (animated texture `fusion_plasma`) | existing strip | — | yes | lit=true | — | `lit` | none (synced already) | exists on main: main |

### starhaven:fusion_reactor_part

**Fusion Reactor (part cells)** — class: `static`. Process: Placed/removed by the controller; `part` 1..7 = cell index, `facing` = controller's.

Static: no moving or changing parts (delivered with its parent — see the parent machine).

### starhaven:odyssey_reactor

**Odyssey Reactor** — class: `continuous`. Process: No block entity and no block state beyond `facing`; the ship's reactor state lives in the Odyssey record (server) and is shown only in the panel.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| plasma | `column faces` | — | — | uv (animated texture) | 16 frames, frametime 2 | — | yes | always today (block is always lit 9) | — | none synced | to stop it when the ship reactor is off: add a `lit` state set from the Odyssey record (our job) | new (we write the BER / mapping) |

## Energy storage

### starhaven:battery

**Battery** — class: `level`. Process: Charges from the grid's surplus and discharges into demand; every second sets `charge` 0–4 from stored/capacity (≥ 1 while not empty).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charge gauge | `charge_0..charge_4 (baked layers)` | — | — | visibility | step | — | no | block state `charge` 0–4 | — | block state `charge` (synced, updated every 20 ticks) | none (synced already) | new (we write the BER / mapping) |
| flow pulse (optional) | `anim_pulse` | — | — | translate along the strap | 0.9 cycles/s | — | yes | energy moving in/out | still | `flow` +1/−1/0 exists only on branch c9cd1e5 and only for the Battery Bank | extend `flow` sync to the Battery (our job) | new (we write the BER / mapping) |

### starhaven:battery_bank

**Battery Bank** — class: `level`. Process: As the Battery; `charge` 0–4 drives per-cell gauges and the status lamp.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charge gauges | `charge_0..4` | — | — | visibility | step | — | no | `charge` | — | block state `charge` 0–4 (synced) | none (synced already) | exists on main: main |
| charge pulses | `anim_pulse ×4` | — | z | translate | each pulse runs bus z 9.75 → cell z 7 (charging) or back (discharging) at y 13.75, x = 3.25/6.5/9.75/13; 0.9 cycles/s, phase offset 0.27 per cell | — | yes | flow ≠ 0 | flow = 0 (nothing drawn) | BE `flow` +1/−1/0 (synced on change) — branch c9cd1e5 only | none (synced already) | available after integration (branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged)) |

### starhaven:storm_capacitor

**Storm Capacitor** — class: `level`. Process: Behaves like every battery: `charge` 0–4 from stored/capacity.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charge bands | `charge_0..4` | — | — | visibility | step | — | no | `charge` | — | block state `charge` (synced) | none (synced already) | new (we write the BER / mapping) |
| arc | `anim_arc (emissive quad between electrodes)` | — | — | uv (animated texture, 8 frames, frametime 1) or flicker | flicker | — | yes | charge ≥ 1 | charge = 0 | block state `charge` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:ship_power_tap

**Ship Power Tap** — class: `powered`. Process: Moves energy between the ship record and the grid; `lit` = energy moved last tick (in or out).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| flow display | `state_lit` | — | — | emissive (+ optional scrolling arrows, animated texture) | — | — | yes | lit=true | lit=false | `lit` (synced); direction in/out **not synced** | optional direction state | new (we write the BER / mapping) |

### starhaven:power_cable

**Power Cable** — class: `static`. Process: `north/east/south/west/up/down` = neighbour conducts power; grids flood-fill through it.

Static: no moving or changing parts.

### starhaven:vehicle_charging_pad

**Vehicle Charging Pad** — class: `powered`. Process: Every 10 ticks: `lit` = energy or air delivered to a vehicle.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charging chase | `state_lit: edge lights` | — | — | uv (animated texture chase) | 8 frames, frametime 2 | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

## Oxygen & life support

### starhaven:oxygen_generator

**Oxygen Generator** — class: `processing`, `level`. Process: Water from a canister/bucket/ice in slot 0 or from a touching Water Extractor; output to the buffer, the network, and a portable tank in slot 1. Status RUNNING/NO_WATER/NO_POWER/FULL/DISABLED; `lit` = RUNNING; `water` 0–3 and `oxygen` 0–3 block states show water in the cell and the buffer.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| electrolysis bubbles | `water_N_lit faces` | — | — | uv (animated texture `electrolysis_bubbles`, 16 frames) | bubble columns rise 1 px/frame | — | yes | lit=true and water ≥ 1 | lit=false: still water | `lit`, `water` (synced) | none (synced already) | exists on main: main |
| water level | `water_1..3` | — | — | visibility | step | — | no | `water` 0–3 | — | block state (synced) | none (synced already) | exists on main: main |
| O₂ buffer bars | `oxygen_0..3` | — | — | visibility | step | — | no | `oxygen` 0–3 | — | block state (synced) | none (synced already) | exists on main: main |
| compressor fan | `anim_fan` | (12.5, 5.5, 2.5) | z | rotate | target 24 °/tick when lit; ease 0.05/tick up, 0.025/tick coast | spin-up ≈ 1 s, coast ≈ 2 s | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | available after integration (branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged)) |
| gas bubbles in sight tube | `anim_gas ×3` | — | x | translate | x 6 → 8.5 at y 13.75 ± 0.2 (sine), z 12.75; 1.4 cycles/s, 3 bubbles 1/3 apart | — | yes | lit=true | not drawn | `lit` | none (synced already) | available after integration (branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged)) |

### starhaven:oxygen_storage_tank

**Oxygen Storage Tank** — class: `level`. Process: `level` 0–4 = fill; right-click with a portable tank pours in, sneak-right-click fills the portable tank, empty hand shows the gauge.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fill level | `level_0..4` | — | — | visibility | step | — | no | block state `level` 0–4 | — | block state `level` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:large_oxygen_storage_tank

**Large Oxygen Storage Tank** — class: `level`. Process: As the Oxygen Storage Tank.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fill level | `level_0..4` | — | — | visibility | step | — | no | `level` 0–4 | — | block state `level` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:oxygen_distributor

**Oxygen Distributor** — class: `processing`. Process: Valves close while the habitat is breached/venting; 4 E/t while serving; `lit` = FILLING or STABLE.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fan | `anim_fan` | grille centre, e.g. (8, 8, 1.5) | z | rotate | 18 °/tick | ease 0.05 up / 0.02 coast | yes | lit=true | lit=false | `lit` (synced); FILLING vs STABLE **not synced** | optional `filling` flag to spin faster while filling | new (we write the BER / mapping) |

### starhaven:oxygen_refill_station

**Suit Refill Station** — class: `interaction`, `powered`. Process: `lit` = the network had oxygen last check. Refills happen on right-click (no block state for it).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| refill | `anim_reel` | reel axle | x | rotate one turn + screen flash | 20 ticks | — | no | a player refills | after 20 ticks | refill event — **not synced** | block event on refill (`level.blockEvent`) | new (we write the BER / mapping) |

### starhaven:oxygen_pipe

**Oxygen Pipe** — class: `static`. Process: Six connection properties = neighbour is in `#starhaven:oxygen_conductors`.

Static: no moving or changing parts.

### starhaven:water_extractor

**Water Extractor** — class: `processing`. Process: 20 E/t while working; `lit` = working; the deposit is never used up.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| bore | `anim_bore` | (8, 8, 8) | y | rotate | 12 °/tick | ease 1 s | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| pump piston | `anim_piston` | — | y | translate 0→1.5 px | period 30 ticks | — | yes | lit=true | rest at 0 | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:atmospheric_processor

**Atmospheric Processor** — class: `processing`. Process: 10 s at 40 E/t per canister; only on Mars' surface under open sky; water from slot 0 or a touching Water Extractor; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| intake fan | `anim_fan` | (8, 14, 8) | y | rotate | 20 °/tick | ease 1 s / coast 2 s | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:life_support_core

**Life-Support Core** — class: `continuous`. Process: No block entity or state beyond `facing`; the ship's air state is in the Odyssey record.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| scrubber fan | `anim_fan` | (8, 13, 8) | y | rotate | 10 °/tick | — | yes | always (no state today) | — | none synced | add `lit` from the ship's life-support state (our job) | new (we write the BER / mapping) |

### starhaven:ship_oxygen_tap

**Ship Oxygen Tap** — class: `powered`, `interaction`. Process: `lit` = oxygen moved in or out last cycle; the "fill tanks" switch is a BE field (not a block state).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| valve wheel | `anim_wheel` | wheel centre | z | rotate 90° on toggle | 10 ticks | — | no | "fill tanks" switched | — | BE field — **not synced** | sync the switch in an update tag or a block state | new (we write the BER / mapping) |

### starhaven:atmosphere_controller

**Atmosphere Controller** — class: `powered`. Process: Rescans every period and on hull changes; `lit` = room sealed. Makes no air (an Oxygen Distributor fills the room).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| room lamp | `lit/unlit` | — | — | visibility | step | — | no | lit=true (sealed) | lit=false | `lit` (synced) | none (synced already) | exists on main: main |

### starhaven:shelter_core

**Shelter Core** — class: `static`. Process: Holds the shelter's oxygen; no block states.

Static: no moving or changing parts.

## Industrial machinery

### starhaven:fuel_refinery

**Fuel Refinery** — class: `processing`. Process: 20 E/t while working; fills a touching Fuel Storage Tank directly; `lit` = working (light 8).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| burner flame | `state_lit: flame window` | — | — | uv (animated texture, 8 frames, frametime 2) | flicker | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| sight-glass bubbling | `state_lit: sight glass` | — | — | uv (animated texture) | slow | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:fuel_storage_tank

**Fuel Storage Tank** — class: `level`. Process: `level` 0–4 = fill; right-click with Fuel Canisters pours in, sneak + empty hand draws one canister; a touching Fuel Refinery/Atmospheric Processor fills it.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fill level | `level_0..4` | — | — | visibility | step | — | no | `level` 0–4 | — | block state `level` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:arc_furnace

**Arc Furnace** — class: `processing`. Process: Processes slot 0 into slot 1 while powered; `lit` = working (light 12).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| electrodes | `anim_electrodes` | — | y | translate ±1 px (each rod own phase) | period 40 ticks | — | yes | lit=true | raised, still | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| arc flicker | `state_lit: seam` | — | — | uv (animated texture) | 8 frames, frametime 1 | — | yes | lit=true | — | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:regolith_processor

**Regolith Processor** — class: `processing`. Process: Consumes slot 0, pushes O₂ to its 1-tank buffer/network, by-product to slot 1; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| grinding drum | `anim_drum` | drum axle, e.g. (8, 9, 8) | x | rotate | 10 °/tick | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| sieve shake | `anim_sieve` | — | x | translate ±0.5 px | period 6 ticks | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:cryo_condenser

**Cryo Condenser** — class: `processing`. Process: Processes slot 0 into slot 1; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| compressor fan | `anim_fan` | fan centre on the back | z | rotate | 16 °/tick | — | yes | lit=true | lit=false | `lit` | none (synced already) | new (we write the BER / mapping) |
| frost shimmer | `state_lit: cylinder` | — | — | uv (animated texture) | slow | — | yes | lit=true | — | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:deep_cryo_plant

**Deep Cryo Plant** — class: `processing`. Process: 120 E/t, 400 ticks per run; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| compressor piston | `anim_piston` | — | y | translate 0→1.5 px | period 24 ticks | — | yes | lit=true | rest | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:induction_furnace

**Induction Furnace** — class: `processing`. Process: Input slot 0 → output slot 1; status off/idle/no_recipe/full/no_power/working; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| coil glow | `state_lit: coil turns + window` | — | — | uv (animated heat texture) | 8 frames, frametime 3 | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:transfer_node

**Transfer Node** — class: `processing`. Process: 8 E per batch that moved something; holds nothing; `lit` = moved items this period.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| flow chevrons | `state_lit: band` | — | — | uv (scrolling animated texture toward the nozzle) | 8 frames, frametime 1 | — | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:sorting_hub

**Sorting Hub** — class: `processing`. Process: Up to 16 items every 4 ticks for 4 E per batch; status off/no_route/no_power/working/jammed; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| distributor drum | `anim_drum` | (8, 8, 8) | y | rotate in 60° steps | one step per batch (every 4 ticks while working) | — | yes | lit=true | still | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| port mode lamps | `port_* layers` | — | — | visibility | step | — | no | face mode ≠ off | mode off | face modes — **not synced** (menu only) | add face modes to the AutoMachine update tag (`writeSync`) | new (we write the BER / mapping) |

### starhaven:storage_vault

**Storage Vault** — class: `static`, `interaction`. Process: Hoppers/nodes reach it from every side (filter decides what automation may insert); `lit` exists but is **never set** (always unlit).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| drawer open | `anim_drawer` | — | z | translate −2 px (slide out) | 6 ticks | — | no | a player has the vault screen open | screen closed | **not synced** | open-count block event (as vanilla chests) | new (we write the BER / mapping) |
| sort flash | `state_lit: index panel` | — | — | emissive flash | 20 ticks | — | no | Sort pressed | — | **not synced**; `lit` is never set | set `lit` briefly on sort, or a block event | new (we write the BER / mapping) |

## Resource extraction

### starhaven:asteroid_drill

**Asteroid Drill** — class: `processing`. Process: 30 E/t; output waits in its slot (≤ a stack); `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| drill bit | `anim_bit` | (8, 8, 8) | y | rotate + translate y ±0.5 px | 30 °/tick | ease 1 s | yes | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |

### starhaven:methane_harvester

**Methane Harvester** — class: `processing`. Process: 15 E/t; canister waits in its slot; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| pump | `anim_piston` | — | y | translate 0→2 px | period 20 ticks | — | yes | lit=true | rest | `lit` | none (synced already) | new (we write the BER / mapping) |
| flare | `state_lit: flame quad` | — | — | uv (animated texture) | 8 frames, frametime 2 | — | yes | lit=true | — | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:atmospheric_collector

**Atmospheric Collector** — class: `processing`. Process: Output to its single slot; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| scoop dish | `anim_dish` | (8, 12, 8) | y | rotate | 2 °/tick | — | yes | lit=true | lit=false (coast) | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:deep_drill

**Deep Drill** — class: `processing`. Process: 120 E/t, 200 ticks per cycle; output into a touching chest/barrel, else its own 2 slots; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| bit | `anim_bit` | (8, 8, 8) | y | rotate | 24 °/tick | ease 1.5 s | yes | lit=true | lit=false | `lit` | none (synced already) | new (we write the BER / mapping) |
| cable drum | `anim_drum` | drum axle | x | rotate | 4 °/tick | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:nebula_gas_collector

**Nebula Gas Collector** — class: `processing`. Process: 140 E/t for 600 ticks per canister; `lit` = working (light 9).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| iris vanes | `anim_vanes` | (8, 12, 8) | y | rotate | 6 °/tick | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |
| gas swirl | `state_lit: funnel inner faces` | — | — | uv (animated texture, ember orange→magenta) | 16 frames, frametime 2 | — | yes | lit=true | — | `lit` | none (synced already) | new (we write the BER / mapping) |

### starhaven:orbital_collector

**Orbital Collector** — class: `processing`. Process: Open space above, 40 E/t while working; keeps one stack of catch; status idle/working_<catch>; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| sail array | `anim_array` | (8, 4, 8) | y | rotate | 1.5 °/tick | ease 2 s | yes | lit=true | lit=false (coast) | `lit` (synced); the catch kind (status) is **not synced** | optional: catch index for a coloured glow per orbit | new (we write the BER / mapping) |

### starhaven:excavator

**Excavator** — class: `processing`. Process: 40 E/t; each block takes 4 + 4·hardness ticks; synced `On`, `Size`, `Preview`, `Layer` (the pit outline is drawn by `AreaRenderer`); `lit` = on and working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| spindle + bit | `anim_bit` | spindle axis, current (8, 8, 12.5) | y | rotate | 24 °/tick | ease 1 s | yes | lit=true | lit=false | `lit` (synced); `Layer` (synced) could drive a depth counter on the screen | none (synced already) | new (we write the BER / mapping) |

## Manufacturing

### starhaven:fabricator

**Fabricator** — class: `processing`, `interaction`. Process: After each craft the block state `working` turns on for 60 ticks (extended by further crafts); the gantry then runs over the print bed. No inventory, no power.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gantry | `anim_bridge` | — | z | translate | z = 4.5 + 7·s(p), p = (t·0.45) mod 2 (s = smoothstep, ping-pong; t in s) ≈ 4.4 s per front-back-front (v2: 5 + 6.5·s) | — | yes | working=true | working=false: not drawn; baked idle layer shows the parked gantry | block state `working` (synced) | none (synced already) | exists on main: FabricatorRenderer (main) |
| tool head | `anim_head`, `anim_nozzle` | — | x | translate | x = 4.5 + 7·s(p), p = (t·1.3) mod 2 ≈ 1.5 s per sweep (v2: 4.5 + 5·s); sparks at the nozzle (animateTick) | — | yes | working=true | — | `working` | none (synced already) | exists on main: main |
| part growth | `anim_layer` | — | y | stack: one more layer per second, max 3 | 1 layer / 20 ticks | — | no | working=true | cleared when idle | `working` | none (synced already) | available after integration (branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged)) |

### starhaven:auto_fabricator

**Auto-Fabricator** — class: `processing`. Process: 160 ticks at 40 E/t per run; ingredients taken all at once at the end; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| arm sweep | `anim_arm`, `anim_head` | arm base, current column (12.25, 9, 11.25) | y (arm) + x (head) | rotate ±30° + translate | period 40 ticks | — | yes | lit=true | parked | `lit` (synced); run progress **not synced** | optional progress step for part growth | new (we write the BER / mapping) |

### starhaven:orbital_crystallizer

**Orbital Crystallizer** — class: `processing`. Process: 30 E/t for 160 ticks per crystal; `lit` = working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| crystal seed | `anim_crystal` | chamber centre (8, 10, 8) | y | rotate + bob ±0.5 px | 3 °/tick | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |
| ring | `anim_ring` | (8, 10, 8) | x | rotate | −2 °/tick | — | yes | lit=true | still | `lit` | none (synced already) | new (we write the BER / mapping) |

## Agriculture & cooking

### starhaven:hydroponic_tray

**Hydroponic Tray** — class: `level`. Process: Random ticks give the crop above extra growth; `water` 0–3 = reservoir (drops by 1 now and then).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| reservoir level | `water_0..3` | — | — | visibility | step | — | no | block state `water` 0–3 | — | block state `water` (synced; not yet used by the blockstate) | none (synced already) | new (we write the BER / mapping) |

### starhaven:galley

**Galley** — class: `processing`. Process: While loaded, if the ingredients make a recipe and the dish slot has room it cooks for the recipe time, then takes the ingredients (and a bowl) and outputs the dish; `lit` = cooking (light 6).

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| hob glow | `state_lit: rings` | — | — | emissive | on/off | — | no | lit=true | lit=false | `lit` (synced) | none (synced already) | new (we write the BER / mapping) |
| pot lid rattle | `anim_lid` | lid centre | y | translate +0.5 px jitter | every 10–30 ticks | — | yes | lit=true | still | `lit`; cooking progress **not synced** | yes — see state | new (we write the BER / mapping) |

### starhaven:crop_harvester

**Crop Harvester** — class: `processing`. Process: 2 E/t while watching, 60 E per plant picked; status off/no_power/full/working/working_harvest; `lit` = on and working.

| Part | Groups | Pivot (px) | Axis | Movement | Speed / duration | Transition | Loop | On | Off | Gameplay state | Sync needed | Status |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| reel | `anim_reel` | reel shaft, current (8, 6, 13) | x | rotate | 6 °/tick; 20 °/tick for 2 s after a pick | — | yes | lit=true | lit=false | `lit` (synced); a pick (status `working_harvest`) is **not synced** | sync a harvest counter/flag in `writeSync` | new (we write the BER / mapping) |
| sensor sweep | `anim_sensor` | mast top, current (12, 14, 10) | y | rotate −45°…+45° | follows the scan cursor (81 columns) | — | yes | lit=true | centre | scan cursor — **not synced** (only the progress in the menu) | cursor in `writeSync` (or client-side sweep, period 81 × 5 ticks) | new (we write the BER / mapping) |
