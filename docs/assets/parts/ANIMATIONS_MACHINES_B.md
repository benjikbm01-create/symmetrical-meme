# Animation specifications - Machines B

Companion to `MACHINES_B.md` (same `starhaven:<id>` anchors; section 0 of that file applies). One section per asset
that has any animation; the static assets are listed at the end of this introduction.

## Conventions

- **Time:** 1 tick = 1/20 s. Durations are in ticks; Blockbench keyframes in seconds = ticks / 20.
- **Pivots** are model pixels of the NORTH-facing model (origin bottom-north-west, +X east, +Y up, +Z south); the game
  turns them with the block. **Axes** are model axes (x, y, z). Positive rotation follows Blockbench.
- **Types:** `rotate`, `translate`, `scale` (a moving group drawn by a block entity renderer); `uv` (an animated
  texture, no renderer - cheapest, preferred for ambient motion); `emissive` (a baked swap between `state_*` groups when
  a block state changes); `visibility` (a baked model per state value).
- **Classes:** `static` (never moves), `continuous` (always running, independent of gameplay), `powered` (on while the
  block is powered/registered), `processing` (on while the machine is working), `interaction` (changes when a player
  uses it), `level` (shows a stored amount in steps), `environment` (driven by a world phenomenon cycle), `entity`
  (not used here).
- **Sync:** a state is usable only if every client knows it. Block states (`lit`, `level`, `open`, `active`, `looted`,
  `room`) are synced automatically. "Needs new synced state" means we must add a block state before the animation can
  exist; deliver the animation anyway, we wire it.
- **Renderer rules** (STAGE7_ART_DIRECTION section 6): only genuinely moving parts get a renderer; they stop (or coast
  down, if mechanical) when the driving state turns off; renderers are culled at a distance (32 px-scale parts, 48
  glows, 64-96 large dishes/rotors seen from afar); no per-frame cost when nothing moves. A chunk that loads shows the
  end pose of a one-shot transition (the client does not replay history).
- **Delivery:** put each animation in the `.bbmodel` as a Blockbench animation named exactly like the "State" column;
  loops as loop mode, one-shots as "once" with the start pose at 0. Animated textures as frame strips with the frame
  time noted.

Static (no animation): `telescope`, `lab_bench`, `habitat_hull`, `habitat_port`, `hull_panel`, `floor_panel`, `structural_frame`, `pressure_window`, `storage_cabinet`, `bunk`, `chair`, `table`, `locker`, `equipment_rack`, `wall_lamp`, `shelter_wall`, `landing_pad`, `landing_pad_marking`, `garage_console`, `vessel_hatch`, `vessel_hull`, `vessel_floor`, `vessel_window`, `vessel_light`, `berth_plaque`, `odyssey_captain_chair`, `odyssey_sofa`, `odyssey_counter`, `odyssey_tank`, `odyssey_railing`, `odyssey_ceiling_light`, `odyssey_arrow_sign`, `odyssey_conduit`, `broken_machinery`, `dead_console`, `cryo_pod`, `hull_breach`.

<a id="starhaven:research_station"></a>

### starhaven:research_station

Research Station. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| analysing (lit) | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true (status WORKING: sample in, power ok) | lit=false (idle, no power, no sample, done) | instant (chunk re-mesh when the block state changes) | block state `lit` set by ResearchStationBlockEntity every 10 ticks; synced (block state) | yes |
| scan sweep | `scan_beam` | [8, 10, 8] | x | translate | 40 | 6 px travel along X (-3..+3 px), sine ease, 40 ticks per cycle | yes | lit=true | lit=false: beam hidden | beam fades in/out over 4 ticks; small BER (view distance 32), or an animated texture on a flat beam plane if Claude prefers no renderer | block state `lit` (synced) | yes |
| screen readout | `screen_lit` | - | - | uv | 32 | 8 frames x 4 ticks (animated texture, .png.mcmeta) | yes | lit=true | lit=false: static dim screen | instant | block state `lit` (synced) | yes |

<a id="starhaven:survey_scanner"></a>

### starhaven:survey_scanner

Orbital Survey Scanner. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| head scan | `head` | [8, 9, 8] | y | rotate | 160 | 2.25 deg/tick (one turn per 8 s) | yes | lit=true (status working) | lit=false: coasts to a stop over 20 ticks and holds its angle | ease-in 20 ticks on start, ease-out 20 ticks on stop (client-side, BER view distance 48) | block state `lit` (synced) | yes |
| lens lit | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:deep_space_observatory"></a>

### starhaven:deep_space_observatory

Deep-Space Observatory. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| shutters open | `shutter_left`, `shutter_right` | [8, 16, 8] | z | rotate | 30 | left -70 deg, right +70 deg over 30 ticks | no | lit becomes true | lit becomes false: close over 30 ticks | ease-in-out; hold open while lit | block state `lit` (synced) | yes |
| tracking | `tube` | [8, 20, 8] | x | rotate | 1200 | slow drift 35 deg -> 45 deg elevation and back over 1200 ticks | yes | lit=true | lit=false: return to 35 deg park over 40 ticks | BER, view distance 64 | block state `lit` (synced) | yes |
| panel lit | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:deep_space_relay"></a>

### starhaven:deep_space_relay

Deep-Space Relay. Classification: **processing, level**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| aligning sweep | `dish`, `feed` | [8, 18, 8] | y | rotate | 600 | 0.6 deg/tick yaw (one turn per 30 s) plus elevation nod +-8 deg on X over 200 ticks | yes | mode=1 (aligning; today: lit=true) | mode 0/2: stop | ease 20 ticks; BER view 96 | proposed block state `mode` (new, synced); today only `lit` | needs new synced state (Claude) |
| locked on | `dish`, `feed` | [8, 18, 8] | y | rotate | 40 | swing to the facing direction, elevation 30 deg, then hold | no | mode=2 (online) | - | ease-out 40 ticks | proposed `mode` (synced) | needs new synced state (Claude) |
| link pulse | `feed_tip` | - | - | emissive | 40 | animated texture 4 frames x 10 ticks | yes | lit=true | lit=false (unlit texture) | instant | block state `lit` (synced) | yes |

<a id="starhaven:interstellar_nav_array"></a>

### starhaven:interstellar_nav_array

Interstellar Navigation Array. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| star map turning | `sphere` | [8, 9, 8] | y | rotate | 200 | 1.8 deg/tick | yes | lit=true | lit=false: stops, sphere drawn with the unlit material | ease 20 ticks; BER view 48 | block state `lit` (synced) | yes |
| spike tips lit | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:horizon_array"></a>

### starhaven:horizon_array

Horizon Array. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| detector rings | `pod_rings` | - | - | uv | 48 | 6 frames x 8 ticks animated texture, light climbing the boom | yes | lit=true | lit=false | instant | block state `lit` (synced) | yes |

<a id="starhaven:data_terminal"></a>

### starhaven:data_terminal

Data Terminal (abandoned site). Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| data recovered | `state_unlooted`, `state_looted` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | looted=false: screen lit (amber) | looted=true: screen dark, slot empty | instant (chunk re-mesh when the block state changes) | block state `looted` (synced) | yes |

<a id="starhaven:project_console"></a>

### starhaven:project_console

Project Console. Classification: **processing, level**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| working | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |
| progress segments | `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `seg_7`, `seg_8` | - | - | visibility | - | segment n lit when progress >= n/8 | no | proposed block state `progress` 0-8 (new) | - | instant | needs a new synced state; today only `lit` | needs new synced state (Claude) |

<a id="starhaven:airlock_door"></a>

### starhaven:airlock_door

Airlock Door (prefab module). Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| open/close | `leaf` | [1.5, 0, 1.5] | y | rotate | - | instant 90 deg model swap (vanilla door) | no | open=true | open=false | instant (no renderer) | block state `open` (synced) | yes |

<a id="starhaven:habitat_elevator"></a>

### starhaven:habitat_elevator

Elevator Pad. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| ring chase | `top_ring` | - | - | uv | 40 | 4 frames x 10 ticks (animated texture) | yes | always | - | - | none (constant) | not needed (client-side, constant) |

<a id="starhaven:ceiling_panel"></a>

### starhaven:ceiling_panel

Ceiling Panel. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| switched | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true (switched on) | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:airlock_hatch"></a>

### starhaven:airlock_hatch

Airlock Hatch. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| open/close | `leaf` | [1.5, 0, 1.5] | y | rotate | - | instant model swap (vanilla door) | no | open=true | open=false | instant | block state `open` (synced) | yes |
| seal lamp | `lamp_closed`, `lamp_open` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | open=false: green lamp | open=true: amber lamp | instant (chunk re-mesh when the block state changes) | block state `open` (synced) | yes |

<a id="starhaven:atmosphere_controller"></a>

### starhaven:atmosphere_controller

Atmosphere Controller. Classification: **level, continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| sealed | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true (room sealed) | lit=false (open / no room) | instant (chunk re-mesh when the block state changes) | block state `lit` set by AtmosphereControllerBlockEntity (synced) | yes |
| vent flutter | `vent` | - | - | uv | 16 | 4 frames x 4 ticks | yes | lit=true | lit=false | instant | `lit` (synced) | yes |

<a id="starhaven:science_desk"></a>

### starhaven:science_desk

Science Desk. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| screen | `screen` | - | - | uv | 40 | 5 frames x 8 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:display_case"></a>

### starhaven:display_case

Display Case. Classification: **interaction, continuous**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| item turntable | `(item, drawn by BER)` | [8, 8.8, 8] | y | rotate | 240 | 1.5 deg/tick (gameTime x 1.5), plus a bob of +-0.02 block (sin(t/20)) | yes | an item is in the case | case empty (nothing drawn) | none | DisplayCaseBlock.Entity item, synced by block-entity update packet | yes |

<a id="starhaven:status_display"></a>

### starhaven:status_display

Status Display. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| screen | `screen` | - | - | uv | 60 | 6 frames x 10 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:shelter_core"></a>

### starhaven:shelter_core

Emergency Shelter Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| beacon blink | `lamp` | - | - | uv | 40 | 2 frames x 20 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:docking_port"></a>

### starhaven:docking_port

Docking Port. Classification: **interaction, continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| clamp arm | `arm_upper`, `arm_lower`, `umbilical_head` | [8, 12, 2] | x | rotate | 40 | arm_upper -60 deg, arm_lower +80 deg (pivot 8,12,-2), head level; 40 ticks | no | lit becomes true (craft docked): arm swings out to the craft | lit becomes false (craft left): arm folds back over 40 ticks | ease-in-out; BER view 64 (client remembers last state to animate the change; a chunk loading in shows the end pose) | block state `lit` (synced) | yes |
| beacon | `beacon_red` | - | - | uv | 40 | blink 10 on / 30 off (animated texture) | yes | always | - | - | none | not needed (client-side, constant) |
| docked lamp | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true: green lamp + screen | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:landing_light"></a>

### starhaven:landing_light

Landing Light. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| pulse | `lens` | - | - | uv | 40 | 4 frames x 10 ticks brightness pulse | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:fuel_storage_tank"></a>

### starhaven:fuel_storage_tank

Fuel Storage Tank. Classification: **level**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| fuel level | `fluid_l1`, `fluid_l2`, `fluid_l3`, `fluid_l4` | - | - | visibility | - | fluid column height = level x 3 px in the sight glass | no | level n shows fluid_l1..fluid_ln | level 0: empty glass | instant (5 baked models) | block state `level` set by FuelTankBlockEntity.set (synced) | yes |

<a id="starhaven:shipyard_console"></a>

### starhaven:shipyard_console

Shipyard Console. Classification: **interaction**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| hologram turn | `hologram` | [8, 18, 8] | y | rotate | 160 | 2.25 deg/tick | yes | lit=true (ship docked in range) | lit=false: hologram hidden | fade 8 ticks; BER view 32 | block state `lit` (synced) | yes |
| screen | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:flagship_yard"></a>

### starhaven:flagship_yard

Flagship Yard. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gantry travel | `gantry` | [8, 14, 8] | z | translate | 120 | 8 px back and forth along Z, sine | yes | lit=true (building) | lit=false: parks at z 8 over 20 ticks | BER view 32 | block state `lit` (synced) | yes |
| work lights | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:hub_console"></a>

### starhaven:hub_console

Hub Console. Classification: **powered**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| registered | `state_lit`, `state_unlit` | - | - | emissive | - | instant swap of the state_lit / state_unlit groups (baked multipart, no renderer) | no | lit=true (hub registered) | lit=false | instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:vehicle_charging_pad"></a>

### starhaven:vehicle_charging_pad

Vehicle Charging Pad. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| charging ring | `ring` | - | - | uv | 32 | 4 frames x 8 ticks, light running round the ring | yes | lit=true | lit=false (dark ring) | instant | block state `lit` (synced) | yes |

<a id="starhaven:helm_console"></a>

### starhaven:helm_console

Helm Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| chart screen | `screen_main` | - | - | uv | 64 | 8 frames x 8 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:engineering_console"></a>

### starhaven:engineering_console

Engineering Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| gauge needles | `needles` | - | - | uv | 80 | 4 frames x 20 ticks (slight needle jitter) | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:odyssey_reactor"></a>

### starhaven:odyssey_reactor

Odyssey Reactor. Classification: **continuous, powered**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| plasma swirl | `plasma` | - | - | uv | 48 | 8 frames x 6 ticks animated texture | yes | always (today); proposed: reactor running | proposed: dim, no swirl when the reactor is switched off | instant | none today; proposed new block state `lit` | needs new synced state (Claude) |

<a id="starhaven:life_support_core"></a>

### starhaven:life_support_core

Life Support Core. Classification: **continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| scrubber fan | `fan` | [8, 14, 8] | y | rotate | 20 | 18 deg/tick | yes | always | - | BER view 32; or an animated texture behind a grille (preferred, no renderer) | none (constant) | not needed (client-side, constant) |
| bubbles | `electrolyser_water` | - | - | uv | 32 | 8 frames x 4 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:nav_table"></a>

### starhaven:nav_table

Navigation Table. Classification: **continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| hologram | `holo_planet` | [8, 17, 8] | y | rotate | 200 | 1.8 deg/tick | yes | always | - | BER view 32 | none | not needed (client-side, constant) |

<a id="starhaven:comms_console"></a>

### starhaven:comms_console

Comms Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| signal meter | `meter` | - | - | uv | 24 | 6 frames x 4 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:medical_station"></a>

### starhaven:medical_station

Medical Station. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| vitals | `vitals_screen` | - | - | uv | 20 | 5 frames x 4 ticks heartbeat trace | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:ship_power_tap"></a>

### starhaven:ship_power_tap

Ship Power Tap. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| flow chase | `flow_arrows` | - | - | uv | 24 | 3 frames x 8 ticks | yes | lit=true | lit=false (dark arrows) | instant | block state `lit` (synced) | yes |

<a id="starhaven:ship_oxygen_tap"></a>

### starhaven:ship_oxygen_tap

Ship Oxygen Tap. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| flow chase | `flow_arrows` | - | - | uv | 24 | 3 frames x 8 ticks | yes | lit=true | lit=false (dark arrows) | instant | block state `lit` (synced) | yes |

<a id="starhaven:odyssey_console"></a>

### starhaven:odyssey_console

Odyssey Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| screen | `screen` | - | - | uv | 40 | 5 frames x 8 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:deck_map_terminal"></a>

### starhaven:deck_map_terminal

Deck Map Terminal. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| you-are-here blink | `marker` | - | - | uv | 20 | 2 frames x 10 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:odyssey_light_strip"></a>

### starhaven:odyssey_light_strip

Odyssey Light Strip. Classification: **environment**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| theme colour | `diffuser` | - | - | emissive | - | colour multiplier from OdysseyLook.tint (6 themes x 3 zones) | no | player aboard their Odyssey with a non-default look | white | instant re-mesh | VesselRecord.look, synced with the vessel status; chunks re-meshed on change | yes |

<a id="starhaven:odyssey_sign"></a>

### starhaven:odyssey_sign

Odyssey Room Sign. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| symbol change | `face` | - | - | visibility | - | model swap | no | room property | - | instant | block state `room` (synced) | yes |

<a id="starhaven:odyssey_hangar_field"></a>

### starhaven:odyssey_hangar_field

Hangar Field. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| shimmer | `field` | - | - | uv | 80 | 8 frames x 10 ticks, interpolated | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:survey_beacon"></a>

### starhaven:survey_beacon

Survey Beacon. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| lamp blink | `lamp` | - | - | uv | 40 | 2 frames (bright 30 / dim 10 ticks) | yes | always | - | - | none (colour from the block entity, synced by update packet) | yes |

<a id="starhaven:leaking_reactor_core"></a>

### starhaven:leaking_reactor_core

Leaking Reactor Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| leak flicker | `cracks` | - | - | uv | 30 | 6 frames x 5 ticks irregular flicker | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:ship_log"></a>

### starhaven:ship_log

Ship's Log Terminal. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| cursor blink | `screen` | - | - | uv | 20 | 2 frames x 10 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:emergency_light"></a>

### starhaven:emergency_light

Emergency Light. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| flicker | `lamp` | - | - | uv | 60 | mostly on, 2 short dips per cycle | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:arc_conduit"></a>

### starhaven:arc_conduit

Arcing Conduit. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| arc | `state_active` | - | - | uv | 6 | 3 frames x 2 ticks crackle | yes | active=true (last 31 ticks of each 100-tick cycle) | active=false | instant | block state `active` set by Emitter.setActive (synced) | yes |

<a id="starhaven:gravity_eddy"></a>

### starhaven:gravity_eddy

Gravity Eddy. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| active phase | `state_active`, `state_idle` | [8, 8, 8] | y | emissive | 100 | swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 100 ticks) | instant | block state `active` set by Emitter.setActive (synced) | yes |
| idle drift | `core` | [8, 8, 8] | y | uv | 80 | slow 8-frame texture loop | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:plasma_lattice"></a>

### starhaven:plasma_lattice

Plasma Lattice. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| active phase | `state_active`, `state_idle` | [8, 8, 8] | y | emissive | 40 | swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 40 ticks) | instant | block state `active` set by Emitter.setActive (synced) | yes |
| idle drift | `core` | [8, 8, 8] | y | uv | 80 | slow 8-frame texture loop | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:signal_source"></a>

### starhaven:signal_source

Signal Source. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| active phase | `state_active`, `state_idle` | [8, 8, 8] | y | emissive | 60 | swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 60 ticks) | instant | block state `active` set by Emitter.setActive (synced) | yes |
| idle drift | `core` | [8, 8, 8] | y | uv | 80 | slow 8-frame texture loop | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:strange_object"></a>

### starhaven:strange_object

Strange Object. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| active phase | `state_active`, `state_idle` | [8, 8, 8] | y | emissive | 120 | swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 120 ticks) | instant | block state `active` set by Emitter.setActive (synced) | yes |
| idle drift | `core` | [8, 8, 8] | y | uv | 80 | slow 8-frame texture loop | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:tidal_buoy"></a>

### starhaven:tidal_buoy

Tidal Warning Buoy. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| strobe | `lamp` | - | - | uv | 40 | on 6 / off 34 ticks | yes | always | - | - | none | not needed (client-side, constant) |

<a id="starhaven:gravity_well_core"></a>

### starhaven:gravity_well_core

Gravity Well Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups | Pivot (px) | Axis | Type | Duration (ticks) | Speed | Loop | Activates | Deactivates | Transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| core pulse | `core` | - | - | uv | 60 | 6 frames x 10 ticks | yes | while the well is active in that dimension | - | - | none (dimension rule) | not needed (client-side, constant) |
