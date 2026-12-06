# Starhaven craft animations (spacecraft, vehicles, worn jetpack)

Workstream ASSETS-CRAFT, 2026-12-06, from the code at commit `91fda1a` and the 7K flight-overhaul branch
(`worktree-agent-aff461fad6d8284e8`, commit `9c7b3a5`, work in progress). Public file, no Stage 7 spoilers.
Geometry, seats and attachment points: `docs/assets/SPACECRAFT_SPECIFICATIONS.md` and
`docs/assets/VEHICLE_SPECIFICATIONS.md` (their §1 Conventions apply here).

## 0. How to read these tables

- **Frame:** the delivery (Blockbench) frame of the spec files: 1 unit = 1 px = 1/16 block (Odyssey: 1 unit =
  1/4 block), origin on the ground contact plane, +Y up, nose −Z, port −X, starboard +X.
- **Pivot:** model pixels in that frame. A child pivot written "+(…)" is relative to its parent's pivot.
- **Axis:** X, Y or Z of that frame. Rotation direction is described by its effect (e.g. "bottom edge swings aft"),
  because sign conventions differ between Blockbench and our `ModelPart` code; we convert on import.
- **Type:** `rotate`, `translate`, `scale`, `emissive` (brightness of a `_lights`/`_strobe`/`_thrust` texture mask),
  `visibility` (bone shown or hidden), `uv` (texture region swap).
- **Ticks:** 20 ticks = 1 second. "t" = `STATE_TICKS` (ticks spent in the current state, synced).
- **Status:** ✅ **exists** (the renderer does it today, keep the timing), **7K** (new state from the 7K flight
  overhaul; already in its renderer or its server logic), 🛠 **new** (asked for by this spec; the signal is named,
  and if it is not synced yet the "Source" says what we will add).
- **Deliver:** keyframes for every 🛠/7K row in the `.bbmodel` (one Blockbench animation per row, named as the
  "Animation" column), so we can read the poses and timing. We re-implement them procedurally in the renderer from
  the state; your keyframes are the reference, not runtime data. Whole-body motion (lift-off, pitch, bob, sway) is
  **never** keyed on the root: it comes from the entity position and the `riderPitch/riderRoll/riderLift` hooks so
  the seated players and the first-person camera move with it.

## 1. Signals

| Signal | Kind | Values / meaning | Status |
|---|---|---|---|
| Shuttle `STATE` | synced int (`SkylarkEntity.State` ordinal) | 0 `LANDED`, 1 `LAUNCHING`, 2 `TRANSIT`, 3 `ARRIVING`, 4 `FLYING` (retired by 7K), 5 `DESCENDING`, 6 `COUNTDOWN`, 7 `MANEUVER` | ✅ (6, 7: 7K) |
| Shuttle `STATE_TICKS` | synced int | ticks in the state | ✅ |
| Shuttle constants (7K) | — | `COUNTDOWN_TICKS` 100, `HOLD_TICKS` 30, `ASCENT_TICKS` 110 (LAUNCHING lasts 140), `DESCENT_TICKS` 150, `ARRIVAL_HEIGHT` 90 blocks | 7K |
| Shuttle `ANCHOR`, `LIMIT` | synced (7K) | centre of the maneuvering area; why the last maneuvering move was refused | 7K |
| `touchdownAt` | client field (7K) | client tick at which `ARRIVING/DESCENDING → LANDED` was seen | 7K |
| Passenger list | vanilla, synced to all clients | a client can see a player board or leave | ✅ (used as a trigger) |
| `DOCKED` | 🛠 new synced boolean | the shuttle is attached to a Docking Port (`dockedAt` exists but is server-only) | 🛠 we add |
| `MOVE` | 🛠 new synced byte (optional) | maneuvering input direction (forward/back/strafe/turn), for RCS puffs and a ≤ 2° lean | 🛠 we add if used |
| Vessel `STATE`, `STATE_TICKS` (Wayfarer, Odyssey) | synced | 0 `LANDED` (Odyssey: parked), 1 `LAUNCHING` (departing), 2 `TRANSIT`, 3 `ARRIVING` | ✅ |
| Vehicle `ENERGY`, `LIGHTS`, `CHARGING`, `UPGRADES`, `OXYGEN` | synced | battery; headlights switch; > 0 for 10 ticks after a pad charge; upgrade bitmask (bit = `VehicleUpgrade` ordinal); cabin air | ✅ |
| Rover `wheelRoll`, `bodyPitch/Roll`, `bob` | client, computed from motion on every client | wheel angle; suspension | ✅ |
| Rover `clientSteer` | client, **driver only** | −1..1 steering input; other players see straight wheels | ✅ (limited) |
| Exosuit `walkPhase`, `walkAmount` | client, computed from motion on every client | stride phase (+moved·2.2 rad per tick), stride strength 0..1 | ✅ |
| Exosuit `boosting()` | **server-only** today (`boostTicks`) | jump jets firing | 🛠 we sync it |
| Driver `swinging` | vanilla player arm swing, synced | the driver is mining/using | ✅ |
| Sub `propeller` | client | angle, `+= min(1.2, moved·6 + 0.15 if piloted and powered)` rad per tick | ✅ |
| Jetpack thrust | **local client only** | thrust held this tick | 🛠 we broadcast it |
| Jetpack fuel | item data component `starhaven:jetpack_fuel` on the chestplate, visible to all clients | 0..600 ticks | ✅ |

## 2. Shuttles: Skylark, Kestrel, Condor

The three share one state machine and renderer (`SpacecraftRenderer`); only pivots differ. Pivots per craft:

| Part | Skylark | Kestrel | Condor |
|---|---|---|---|
| Hatch bone | `hatch` aft door (−6..6, 11..28, 28..29), hinge top edge (0, 28, 29) | `canopy_port` port side glass + rail (−13..−12, 25..43, −33..+5), hinge along the roof edge (−13, 43, −14) | `ramp` (−15..15, 11..39, 44..46), hinge bottom edge (0, 11, 46); rams `ram_l/_r` top mounts (∓17, 36, 45) |
| Legs (hinge pivots) | `leg_fl/fr` (∓12, 9.56, −7), `leg_rl/rr` (∓12, 9.56, 18) | `leg_nose` (0, 11, −46), `leg_l/_r` (∓15, 15.67, 14) | `leg_fl/fr` (∓24, 9.69, −50), `leg_rl/rr` (∓24, 9.69, 26) |
| Strut piston (child) | `piston` 3 px travel inside a 6 px strut | nose 4 in 6; mains 5 in 10 | 3 in 6 |
| Gear retraction today (straight up) | 5 px | 15 px | 12 px |
| Lift jets (`plume_lift_*`, down) | (±7, 8, −4), (±7, 8, 18) | (±16, 18, −4), (±16, 18, 24) | (±41, 17, 7) |
| Main jets (`plume_main_*`, aft) | 🛠 new at (±11, 22, 38) | (±8, 23, 55) | none |
| Max climb-out pitch / pivot height | 8° / 22.4 px | 6° / 24 px | 0° |
| Countdown beacon (🛠 new emissive) | front of the top fin step (−1..1, 41..43, 19..21) | on the spine behind the antenna (−2..2, 35..36, 32..34) | tail boom top (−2..2, 48..49, 46..48) |
| Landing lights (🛠 emissive in `_lights`) | two lamps on the chin underside (±3..±5, 4..5, −44..−42), facing down | chin light (−2..2, 15..17, −56) | chin light (−3..3, 14..16, −87) |
| Dock umbilical (🛠 `umbilical`) | port flank (−14, 12, 0) | port flank (≈ −14, 16, 0) | port sponson face (−27, 16, −10) |
| Condor only | `fan_l/_r` rotor bones, pivots (∓41, 24, 7), axis Y | | |

### 2.1 Animation list (shuttles)

| # | Animation | Groups | Pivot / axis | Type | Duration / speed | Loop | On | Off / transition | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| S1 | `nav_lights` | lights in `_lights` (nav lights, lit windows, displays) | — | emissive | brightness `clamp(1.3 − skyDarken, 0.45, 1.0)` | steady | always | — | renderer | ✅ |
| S2 | `strobe` | `_strobe` mask | — | emissive | double flash: on ticks 0–2 and 5–7 of every 32 | yes | always | — | renderer (`tickCount`) | ✅ |
| S3 | `hatch_cycle` (Skylark door) | `hatch` | (0, 28, 29), X | rotate | open 16 ticks (bottom edge swings aft and up to **100°**), hold 30, close 16 | no | `STATE` = `LANDED` and the client sees a passenger board or leave | closes after the hold; forced shut (8 ticks) on `COUNTDOWN`; stays shut in every other state | passenger list (no new sync) | 🛠 |
| S3k | `hatch_cycle` (Kestrel canopy) | `canopy_port` | (−13, 43, −14), Z | rotate | 12 ticks: lower edge swings out (−X) and up to **70°**; hold 30; close 12 | no | as S3 | as S3. When closed it must reproduce the cockpit glass exactly (the visibility check runs on the closed pose) | passenger list | 🛠 |
| S3c | `ramp` (Condor) | `ramp`, `ram_l`, `ram_r` | ramp (0, 11, 46), X; rams pivot at their top mounts, X, and extend their rods | rotate (+ translate rods) | 40 ticks to lower: the top edge swings aft and down **113°** until the tip rests on Y 0 at Z ≈ 72 (inside the 9-block pad) | no | lowered while `LANDED` from t = 20 (after touchdown) | raised over t 0–40 of `COUNTDOWN`; up in every other state | `STATE`, `STATE_TICKS` | 🛠 |
| S4 | `countdown_beacon` | beacon element | — | emissive (amber) | on for 6 ticks at every t % 20 = 0 (with the server's beep), t 0–100 | yes (5 flashes) | `STATE` = `COUNTDOWN` | off on leaving `COUNTDOWN` (abort → `LANDED`, or → `LAUNCHING`) | `STATE_TICKS` | 7K state, 🛠 visual |
| S5 | `igniter_glow` | `_thrust` mask, short plumes | — | emissive + scale | thrust = `0.12 × ramp(t, 75, 100)` (plume length = thrust) | no | `COUNTDOWN` t ≥ 75 | → S6 | 7K renderer | 7K |
| S6 | `ignition_hold_down` | `_thrust`, all plumes; `piston` of each leg | piston along the strut | emissive + scale; translate | thrust `0.15 + 0.85 × ramp(t, 0, 30)`; pistons extend **+1 px** over t 0–30 as the weight comes off | no | `LAUNCHING` t 0–30 (ship held on the pad, shake 0.15 → 0.8) | lift-off at t = 30 | 7K (`HOLD_TICKS`) | 7K, 🛠 pistons |
| S7 | `gear_retract` | legs (`leg_*` with piston and foot), optional `gear_door_*` | each leg's hinge pivot, axis X | rotate | 20 ticks: legs fold **aft** 90° into the belly (Kestrel nose leg folds forward); doors close over the last 4 ticks. Fallback today: straight translation up by the retraction distance | no | `LAUNCHING` t 50–70 (Wayfarer: t 20–40) | stays up through `TRANSIT` | 7K renderer `deployed = 1 − ramp(t, hold+20, hold+40)` | ✅/7K timing, 🛠 hinged fold |
| S8 | `ascent_burn` | all plumes, `_thrust` | — | emissive + scale | thrust 1.0, flicker `0.9 + 0.08 sin(1.9t) + 0.05 sin(5.3t + 1)` | yes | `LAUNCHING` t > 30 | → `TRANSIT` at t = 140 | renderer | ✅ |
| S9 | `climb_pitch` | whole body (not keyed) | about (0, pivot height, 0), X | rotate (code) | nose up to 8° (Skylark) / 6° (Kestrel), smoothstep over t 60–120 | no | `LAUNCHING` | → 0 in `TRANSIT` | `SkylarkEntity.flightPitch` | ✅ (do not model) |
| S10 | `transit_pose` | lift plumes off; main plumes on; hull full-bright | — | scale + emissive | thrust 0.7 | steady | `STATE` = `TRANSIT` (also pad trips and orbital repositioning) | → `ARRIVING` | renderer | ✅ (🛠 split plume groups) |
| S11 | `landing_lights` | landing-light elements | — | emissive (white) | fade in 10 ticks, steady | steady | `ARRIVING` t ≥ 60, `DESCENDING`, `MANEUVER` | fade out 10 ticks after `LANDED` | `STATE` | 🛠 |
| S12 | `descent_burn` | lift plumes, `_thrust` | — | emissive + scale | thrust 1.0, cut over t 144–150 | no | `ARRIVING` t 0–150 (from 90 blocks up) | → `LANDED` | renderer | ✅ |
| S13 | `gear_deploy` | legs, doors | hinge pivots, X | rotate | reverse of S7, 30 ticks | no | `ARRIVING` t 100–130 (gear sound at t 100) | stays down | renderer `deployed = ramp(t, 100, 130)` | ✅ timing, 🛠 hinged |
| S14 | `touchdown` | `piston` of each leg | along the strut | translate | compress −2 px at +2 ticks, rebound +0.5 at +6, settle 0 at +10 | no | client sees `ARRIVING/DESCENDING → LANDED` (`touchdownAt`) | — | 7K client field | 7K, 🛠 visual |
| S15 | `maneuver_hover` | lift plumes; `_thrust` | — | emissive + scale | thrust 0.35; hover 1.4 blocks up (≤ 3.0), ≤ 0.11 b/tick, turn 2.5°/tick | steady | `STATE` = `MANEUVER` | → `DESCENDING` (thrust 0.45) → `LANDED` | 7K renderer | 7K |
| S15b | `maneuver_rcs` | RCS quad elements | — | emissive flash 2 ticks (+ particles) | on input change | no | `MANEUVER` and `MOVE` ≠ 0 | — | 🛠 `MOVE` | 🛠 optional |
| S16 | `docked` | `umbilical` arm, dock lamp | umbilical root, Y | rotate + emissive | arm swings out from the port flank 60° over 20 ticks; lamp green steady | no | `LANDED` and `DOCKED` | retracts 20 ticks at `COUNTDOWN` or undock | 🛠 `DOCKED` | 🛠 |
| S17 | `fan_spin` (Condor) | `fan_l`, `fan_r` | (∓41, 24, 7), Y | rotate | `0.05 + 1.2 × thrust` rad per tick (counter-rotating) | yes | always | — | thrust value | 🛠 |

Transitions in order: `LANDED` → `COUNTDOWN` (S4, S5; S3 forced shut, S3c ramp raises) → `LAUNCHING` (S6 hold,
S8, S7 at t 50–70, S9) → `TRANSIT` (S10) → `ARRIVING` (S12, S11 from t 60, S13 at t 100–130) → `LANDED` (S14,
S11 fades). Ground parking: `LANDED` → `MANEUVER` (S15, S11) → `DESCENDING` → `LANDED` (S14). Abort during
`COUNTDOWN` returns to `LANDED` (S5 stops, beacon off). Camera shake (7K, code only): last 12 ticks of
`COUNTDOWN` 0.08, hold-down 0.15 → 0.8, arrival 0.1/0.3, maneuvering 0.03, touchdown 0.6 decaying over 10 ticks.

## 3. Wayfarer (shell)

| # | Animation | Groups | Pivot / axis | Type | Duration | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| W1 | lights, strobe | as S1, S2 | — | emissive | — | — | always | — | renderer | ✅ |
| W2 | `airlock_door` | `airlock_door`; lamp (−52..−50, 55..57, 0..2) | slides along +Z | translate 20 px + emissive (lamp green open / red sealed) | 12 ticks | no | `LANDED` and a player within 6 blocks of the door (client check, no sync) | closes 12 ticks after nobody is near; sealed (red) in every other state | `STATE` + client proximity | 🛠 |
| W3 | `launch` | all plumes, legs | strut hinges (±30, 18.52, ±56), nose (0, 20.5, −92), X | emissive + scale; rotate | thrust `ramp(t, 0, 8)`; gear up t 20–40; rises `0.0012·t²` blocks (code) | no | `LAUNCHING` t 0–100 (no hold-down) | → `TRANSIT` | renderer | ✅ (🛠 hinged legs) |
| W4 | `transit` | main plumes (0, 51, 117), (±26, 36, 117) | — | scale + emissive | thrust 0.7, full-bright hull | steady | `TRANSIT` | — | renderer | ✅ |
| W5 | `radiators_deploy` | dorsal `radiator_l/_r` | (∓20, 68, 79), Z | rotate | from 30° cant to 60° over 40 ticks | no | `TRANSIT` t 0–40 | back over 40 ticks in `ARRIVING` t 0–40 | `STATE` | 🛠 optional |
| W6 | `arrival` | lift plumes, legs, floodlights | — | as S12/S13 | thrust cut t 134–140; gear t 90–120; floods on from t 40 | no | `ARRIVING` t 0–140 (from 80 blocks up) | → `LANDED` | renderer | ✅ (🛠 floods) |

## 4. Odyssey (shell; units 1/4 block)

| # | Animation | Groups | Type | Duration / speed | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|
| O1 | `lights` | `_lights` faces (windows, hangar field, nav lights, mast lights) | emissive | `clamp(1.3 − skyDarken, 0.5, 1.0)` | steady | always | — | renderer | ✅ |
| O2 | `strobe` | `_strobe` faces (bow and aft mast) | emissive | double flash ticks 0–2 and 5–7 of every 40 (offset per entity id) | yes | always | — | renderer | ✅ |
| O3 | `drive_glow` | `drive_c`, `drive_l`, `drive_r` thrust discs and bells (`_thrust`) | emissive | 0.18 parked; flicker `0.92 + 0.05 sin(1.7t) + 0.03 sin(4.9t + 1)` otherwise | yes | `STATE` ≠ 0 | back to 0.18 when parked | renderer | ✅ |
| O4 | `drive_spool` | as O3 | emissive | ramp 0.18 → 1.0 over the first 40 ticks of departing; 1.0 → 0.18 over the last 40 of arriving | no | `LAUNCHING` t 0–40; `ARRIVING` t 100–140 | — | `STATE_TICKS` (`DEPART_TICKS` 100, `ARRIVE_TICKS` 140) | 🛠 |
| O5 | `hangar_field_pulse` | `hangar_field` | emissive (uv scroll optional) | brightness 0.7 ↔ 1.0, 60-tick sine | yes | parked | dim to 0.4 while travelling | `STATE` | 🛠 |
| O6 | `dock_port_lamps` | `dock_port_*` frames | emissive (amber) | 1 s on / 1 s off, the four ports in sequence | yes | parked | off while travelling | `STATE` | 🛠 |

The shell itself moves in code (departing: slides forward along its nose `0.006·t²` blocks over 100 ticks; arriving:
glides in from 24 blocks behind over 140 ticks). No hatch animation: boarding is by clicking the hull, and shuttles
use the interior hangar.

## 5. Rover (`starhaven:rover`)

| # | Animation | Groups | Pivot / axis | Type | Speed / duration | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| R1 | `wheel_spin` | `wheel_fl`, `wheel_fr`, `wheel_rl`, `wheel_rr` | hub centres (∓17, 9, −18), (∓17, 9, 16), X | rotate | angle += distance moved / 0.55 blocks per tick (radius 9 px); backward when reversing | yes | moving | stops | client `wheelRoll` (all clients) | ✅ |
| R2 | `steer` | `steer_fl`, `steer_fr` | (∓17, 9, −18), Y | rotate | ±20° × steering input (left input → wheels point left) | — | driver steering | centred | `clientSteer` (driver only; others see 0) | ✅ (🛠 sync for others) |
| R3 | `suspension_body` | whole body (not keyed) | origin; X (pitch), Z (roll) | rotate + translate (code) | pitch ±25°, roll ±20°, eased 25 %/tick; bob `0.025 sin(1.7t)` blocks × speed | — | always | — | `bodyPitch/Roll`, `bob` → `riderPitch/Roll/Lift` | ✅ (do not model) |
| R4 | `suspension_wheel` | `susp_*` (wheel parents) | above each hub, Y | translate | each wheel ±2 px toward the ground sampled under it, eased 30 %/tick | — | moving on uneven ground | settles at 0 | 🛠 client ground sampling (no sync) | 🛠 |
| R5 | `headlights` | `lights` + beams | — | emissive + visibility | on/off instantly | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| R6 | `roof_beacon` | roof beacon element | — | emissive (amber) | 4 ticks on every 20 | yes | moving with a driver | off when parked | 🛠 (motion, client) | 🛠 |
| R7 | `charging` | charge-port lamp | — | emissive (cyan) | 1 s pulse | yes | `CHARGING` > 0 | off | synced | 🛠 visual |
| R8 | `scanner_mast` | `mast` (visibility), `dish` | dish pivot (−5, 30.5, 0), Y | visibility + rotate | dish turns 1 revolution per 80 ticks | yes | `UPGRADES` has `SCANNER_MAST` (bit 4) and a driver | hidden without the upgrade | synced bitmask | 🛠 (mast always drawn today) |
| R9 | `upgrade_parts` | `cargo_rack` (bit 1), `floodlight_bar` (bit 3) | — | visibility | — | — | upgrade fitted | — | `UPGRADES` | 🛠 |
| R10 | `door` (optional) | port door panel | front edge hinge, Y | rotate 70° outward | 8 open, 20 hold, 8 close | no | driver boards or leaves | — | passenger list | 🛠 optional |

## 6. Exosuit (`starhaven:exosuit`)

Walk cycle (existing, `VehicleRenderers.poseExosuit`): `phase` = `walkPhase` (+ distance moved × 2.2 rad per tick:
a full stride every ≈ 16.8 ticks at the top speed of 0.17 b/tick), `amt` = `walkAmount` (eases 30 %/tick toward
speed / 0.17). The starboard leg runs half a cycle (π) behind the port leg; arms swing opposite to the legs.

| # | Animation | Groups | Pivot / axis | Type | Values | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| X1 | `walk_hip` | `leg_l`, `leg_r` | hips (∓12.5, 23.785, −1), X | rotate | rest (thigh 30° back) ± **25.8°** × `sin(phase)` × amt | yes | walking | eases to rest | `walkPhase`, `walkAmount` | ✅ |
| X2 | `walk_knee` | `knee_l`, `knee_r` | +(0, −12, 0) from the hip, X | rotate | extra bend up to **28.6°** × `max(0, sin(phase + π/2))` × amt (bends on the forward swing) | yes | walking | rest (60° bend) | same | ✅ |
| X3 | `walk_foot` | `foot_l`, `foot_r` | +(0, −12, 0) from the knee, X | rotate | **−14.3°** × `sin(phase)` × amt (keeps the foot flat) | yes | walking | flat | same | ✅ |
| X4 | `walk_arms` | `arm_l`, `arm_r` | shoulders (∓12.5, 28.5, −8.5), X | rotate | ± **14.3°**, opposite phase to the same-side leg | yes | walking | rest (10° forward) | same | ✅ |
| X5 | `walk_sway` | whole body (not keyed) | — | code | roll `2.5° × sin(phase) × amt`, lift `0.07 b × |sin(phase)| × amt` | yes | walking | — | `riderRoll/riderLift` | ✅ (do not model) |
| X6 | `drill_spin` | `drill_bit` | +(0, 0, −11) from the elbow, Z (its own axis) | rotate | **1.2 rad/tick** while drilling; idle 0.05 rad/tick | yes | `DRILL_ARM` fitted (bit 5) and the driver is swinging | idle spin | `UPGRADES`, player swing | ✅ |
| X7 | `drill_thrust` | `forearm_r` | elbow, X | rotate | forearm tips down 15° in 3 ticks, back in 3 | per swing | driver swinging with the drill | — | player swing | 🛠 |
| X8 | `claw_grip` | `claw_top`, `claw_bottom` | +(0, ±1.5, −11) from the elbow, X | rotate | jaws close from ±12° to ±2° in 4 ticks, open in 4 | per swing | driver swinging / using (claw arm) | — | player swing | 🛠 (static today) |
| X9 | `jump_jets` | `leg_l`, `leg_r`; `jets_l/_r` flames | hips, X | rotate + emissive/scale | legs swing feet-forward 17° (tuck); flames length 0.6–1.0 flicker | while firing | `JUMP_JETS` fitted (bit 6) and the jets fire | release over 6 ticks | `boosting()` — **server-only today**, 🛠 we sync a flag | ✅ code exists, never seen by clients; 🛠 |
| X10 | `shoulder_lamps` | `lights` + beams | — | emissive | on/off | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| X11 | `upgrade_parts` | drill vs. plain hand on `arm_r`, `jets_*` (bit 6), `pods_*` (bit 7), thermal plating panels (bit 8) | — | visibility | — | — | upgrade fitted | — | `UPGRADES` | 🛠 (drill always drawn today) |

Rule: in every pose of X1–X4 and X7–X9 no part may enter the cockpit view cones (`check_animation` tests this).

## 7. Selkie Submersible (`starhaven:selkie_submersible`)

| # | Animation | Groups | Pivot / axis | Type | Speed | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| U1 | `propellers` | `propeller_left`, `propeller_right` | (∓15.5, 13, 16), Z | rotate (counter-rotating) | `min(1.2, moved × 6 + 0.15)` rad/tick (0.15 idle while piloted and powered; up to ≈ 3.8 rev/s) | yes | piloted / moving | coasts to 0 | client `propeller` | ✅ |
| U2 | `headlights` | `lights` + beams | — | emissive + visibility | on/off | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| U3 | `nav_lamps` | pod-nose lamps, stern light | — | emissive | steady (red port, green starboard, white stern) | steady | always | — | `_lights` | ✅ |
| U4 | `sonar_ping` | sonar dome ring | — | emissive (cyan) pulse 10 ticks | every 60 ticks | yes | `SUB_SONAR` fitted (bit 15) and piloted | — | `UPGRADES` (client timer; the server's cooldown is not synced) | 🛠 |
| U5 | `sample_arm_idle` | `sample_arm` | (11.5, 5.5, −33), X | rotate | ±4° slow sway, 80 ticks | yes | piloted | rest | client time | 🛠 optional |
| U6 | `upgrade_parts` | `cargo_pod` (bit 13), `floodlights` (bit 14), pressure-hull bands (bit 12) | — | visibility | — | — | fitted | — | `UPGRADES` | 🛠 |

The hull stays level in game (no body pitch): do not tilt the model when diving.

## 8. Worn jetpack (`starhaven:jetpack`)

| # | Animation | Groups | Pivot / axis | Type | Values | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| J1 | `visible` | `jetpack` | player body (0, 24, 0) | visibility | — | — | the chestplate carries the jetpack module | hidden | equipment (synced by vanilla) | 🛠 |
| J2 | `thrust_flames` | `flame_l`, `flame_r` | nozzle exits (∓3, 10, 6), −Y | scale (length 0.6–1.0, new random value every tick) + emissive | ignite in 2 ticks, fade in 4 | while thrusting | jump held in the air with fuel | fade | local client; 🛠 broadcast so others see it | 🛠 |
| J3 | `nozzle_glow` | `nozzle_l/_r` emissive | — | emissive | heats 0 → 1 in 10 ticks of thrust, cools over 40 ticks | — | thrusting | cooling | as J2 | 🛠 |
| J4 | `fuel_gauge` | gauge element (3 segments) | — | uv/emissive | segments lit = ceil(3 × fuel / 600) | — | always | — | `starhaven:jetpack_fuel` | 🛠 |

Existing effects that stay: a flame particle every 4 ticks below the player and the `starhaven:exosuit.jets`
sound every 8 ticks (pitch 1.4).
