# Starhaven planetary vehicles: asset specifications (rover, exosuit, Selkie, worn jetpack)

Workstream ASSETS-CRAFT, written 2026-12-06 from the code at commit `91fda1a` (Stage 7 interim). Public file, no
Stage 7 spoilers. Spacecraft are in `docs/assets/SPACECRAFT_SPECIFICATIONS.md`; animation tables for everything here
are in `docs/assets/ANIMATION_SPECIFICATIONS.md`.

**How to hand this to the asset author:** `tools/assets/make_batch.py` puts **§1 Conventions** (the
`batch:shared` block) into every vehicle batch, plus the `###` section of each asset and its section of
`docs/assets/ANIMATION_SPECIFICATIONS.md`. General delivery rules: `docs/assets/TECHNICAL_STANDARDS.md` (format `bbmodel_entity`, §6, §11);
where this file is stricter, this file wins.

Skipped here (one line, as asked): the kit, crate and upgrade **items** (`starhaven:pathfinder_rover_kit`,
`starhaven:strider_exosuit_kit`, `starhaven:selkie_submersible_kit`, `starhaven:packed_rover`,
`starhaven:packed_exosuit`, the upgrade items) are flat 16 × 16 inventory icons and belong to the items workstream.

---

<!-- batch:shared:start scope=vehicle,vehicles,starhaven:jetpack -->
## 1. Conventions (include in every batch)

### 1.1 Units and the delivery frame
| Item | Rule |
|---|---|
| Unit | 1 model unit = 1 texel = 1/16 block ("px") |
| Origin | the entity position: centre of the hitbox bottom = the ground contact plane (Y = 0). Wheels, feet and the sub's keel touch Y = 0. |
| Delivery frame | right-handed, **+Y up**, **nose toward −Z** (Blockbench "north"), **port (the driver's left) −X, starboard (right) +X**. All coordinates below are in this frame. |
| Handedness check | Seen from behind looking toward the nose, the red (port) lamp is on your left. Rover: the scanner mast and charge port are on the **port** side; the exosuit's **claw arm is port, drill arm starboard**; the Selkie's sample arm is **starboard**. |
| Our code's frames (reference) | Java `ModelPart` space = (−X, −Y, Z) of the delivery frame (x = port, −y = up). The renderer (`client.vehicle.VehicleRenderers`) turns the model by `180 − yaw` about Y, flips with `scale(−1, −1, 1)`, then applies the whole-body suspension transform (below). |
| Whole-body motion | The renderer moves the **whole model** by `riderLift` (blocks, up), `riderPitch` (degrees, about X through the origin) and `riderRoll` (degrees, about Z). The seat and the first-person camera follow the same values (`CockpitVehicle` contract), so **never bake body tilt or bob into the model**; animate only parts relative to the body. |
| Scale | 1:1. |

### 1.2 Player scale and seat rules
Standing player 28.8 px tall, 9.6 wide, eye 25.92 px. **Seated: eye = seat surface + 16.32 px**, head top = seat +
20.4, feet 9.6 below the seat surface. Body volumes relative to the seat-surface centre S (facing −Z): head X ±4.22,
Y +12.9..+20.4, Z ±4.22 · torso X ±3.75, Y +1.65..+12.9, Z ±1.875 · arms X ±3.75..±8.25, Y +2.31..+13.65, Z −7.03..+2.63
· legs Y −2.1..+3.53, Z −11.44..+2.34, half-width 3.5 (hips) → 7.3 (knees). Seat furniture: cushion 8 wide × 6 deep
centred on S, backrest 8 × 14 × 2 at Z +2..+4, headrest 6 × 6 × 1 at Y S+15..S+21, Z +4..+5. Each vehicle has
**one seat** (the driver); a second player cannot board.

### 1.3 Cockpit visibility (the measured rule, `check_cockpit`; same as the spacecraft)
| Rule | Value |
|---|---|
| Eye clearance | no opaque box within 2.5 px of the eye E |
| Head box | 8 × 8 × 8 px (bottom S + 14.4) touches only the seat/headrest |
| Forward cone | yaw −24°..+24° (step 4°), pitch −10°..+20° (step 5°): rays travel 400 px without hitting an opaque box |
| Side cones | yaw ±55°..±100° (step 9°), pitch 0..15° (step 5°) on both sides |
| Glass | only `glass` may sit in the cones; glass texels RGBA (130, 205, 225, 26), uniform; frames are the 1 px pillars outside the cones |
| Bodies (`check_occupants`) | the driver's head/torso/arms/legs touch nothing but their own seat (tolerance 0.25 px) |
| Animated parts | `check_animation` in `tools/art/generate_vehicle_models.py` re-tests the cones with the arms/legs/wheels in every pose of their animation: **moving parts must never swing into the view cones** |

### 1.4 Hull probes (do not exceed)
The server keeps the hull out of walls with probes built from `VehicleSeats` (`hullHits`, `keepHullOutOfWalls`):
five columns across the hull at the nose and tail reach, from the step height up to the hull height. A model larger
than these numbers will visibly clip into walls; a smaller one is fine.

| Vehicle | Nose reach | Tail reach | Half width | Height |
|---|---|---|---|---|
| Rover | 2.3125 b (37 px) | 1.875 b (30 px) | 1.3125 b (21 px) | 2.375 b (38 px) |
| Exosuit | 1.1875 b (19 px) | 0.875 b (14 px) | 0.875 b (14 px; legs may reach 16.5) | 2.9375 b (47 px) |
| Selkie | 2.5625 b (41 px) | 1.9375 b (31 px) | 1.21875 b (19.5 px) | 1.95 b (31.2 px) |

### 1.5 Groups and render passes
| Group | Pass |
|---|---|
| body (`torso` for the exosuit) and every moving bone | albedo, `entityCutoutNoCull`; plus the `_lights` emissive pass over the body/torso (displays, small lamps) always |
| `glass` | translucent, back-face culled, no depth write (`ShipGlassRenderType`) |
| `lights` | the headlamp boxes; drawn in the albedo pass, and in the emissive pass **only while the headlights are on and the battery is not empty** (`headlights() && energy() > 0`); the light beams (two soft cones, 10 blocks long) are drawn by our code from the lamp positions |

Textures: `<id>.png` + `<id>_lights.png` on the same UV layout. Box UV only, cubes only, 16 px per block, powers of
two, ≤ 256 × 256 per vehicle (current: rover 256², exosuit 256 × 128, Selkie 256²).

### 1.6 Starhaven vehicle look (keep)
Same family as the ships: white enamel panels (`3c454e a3aeb7 c9d1d7 e1e6ea f6f9fa`), teal accents
(`0b3532 16766e 2bb3a8 68d5ca baf2ea`), orange hazard/fuel details (`a24e0e f08a24 f9b35f`), dark steel mechanics
(`1d232a 3b4650 5f6e7b 8d9caa c9d4dc`), lit cyan displays, registrations PF-04 (rover), ST-05 (exosuit), SL-06
(Selkie). Rugged and friendly, readable at a distance; deliberate pixel art, no noise or copied assets.

### 1.7 Delivery per vehicle
One folder per vehicle inside the batch folder (TECHNICAL_STANDARDS §11): `<id>/<id>.bbmodel` (bones named as
below, reference animations included), the albedo texture and its `_lights` layer, and previews
`<id>/<id>_preview_{front,side,top,three_quarter,night,cockpit_eye}.png`. Texture file names follow the existing
ones: `rover`, `exosuit`, and **`submarine`** for the Selkie (`selkie_submersible/submarine.png`,
`selkie_submersible/submarine_lights.png`). The manifest entry's `deliver.files` lists the exact names. The
jetpack has its own list (see its section).
<!-- batch:shared:end -->

---

## 2. Assets

<a id="starhaven:rover"></a>

### starhaven:rover

**Pathfinder Rover** — the four-wheel surface buggy with a glazed cab; carried as a kit, unpacked on
any world. Priority **high** (driven constantly on Mars and beyond), status **needs_improvement** (114 boxes,
256 × 256 atlas, generated).

| Field | Value |
|---|---|
| Entity id / class | `starhaven:rover`, `com.starhaven.vehicle.RoverEntity` (`VehicleEntity`, kind 0) |
| Hitbox (`EntityType.sized`) | 2.6 wide × 2.2 tall blocks (41.6 × 35.2 px) |
| Current model extent | X ±21 (2.62 b), Y 0..38 (2.38 b), Z −37..+30 (4.19 b) |
| Target envelope | within the hull probes: Z −37..+30, X ±21, Y 0..38 |
| Seat | S = (0, 10, −14) px (`VehicleSeats.ROVER_UP` 0.625, `ROVER_FORWARD` 0.875) |
| First-person eye | E = (0, 26.32, −14); 3.1 px clearance, 32 % of the upper sphere visible |
| Third-person camera | 6.5 blocks |
| Movement | top speed 0.42 b/tick (×1.3 with Torque Motors), steps 1.05 blocks (1.5 with Torque Motors), battery 24,000 E |
| Suspension (whole body, existing) | the client samples the ground under four wheel spots (±0.95, ±1.15 blocks) and sets `bodyPitch` (clamp ±25°) and `bodyRoll` (±20°), eased 25 %/tick, plus a bob `0.025·sin(1.7·t)` blocks scaled by speed; they reach the renderer as `riderPitch/riderRoll/riderLift` |

Cockpit:

| Part | Value (px) |
|---|---|
| Cab interior | X −9..+9, Y 8..33, Z −28..−7 |
| Floor / sill / roof | floor Y 5..8; sill **Y 18**; roof Y 33..35 |
| Windshield (glass) | sloped from the sill at Z −30 to the roof at Z −23, X ±10 |
| Side windows (glass) | X ±10..±11, Y 18..33, Z −23..−7, plus 3 stepped wedges each side under the slope |
| Dashboard / console | dash X ±9, Y 14..18, Z −28..−24 (below the sill); side console starboard X +5..+9, Y 8..12, Z −18..−9 beside the hips |
| Rear bulkhead | Z −7..−6 with a painted hatch outline (top at Y 29) |

```text
rover CABIN SECTION (slice |X - 0| <= 1, seen from port): Z across, Y up
      ....................................
      ....................................
      ....................................
      ............................***.....
      .............####################...
      .............####################...
      .............####################...
   32 .............gg................##...
      .............gg.............##.##...
      ............ggg.............##.##...
      ............gg..............##.##..=
      ...........ggg..............##.##..=
      ...........gg...............##.##...
      ...........gg...........E...##.##...
      ..........ggg...............##.##...
   24 ..........gg..............###..##...
      .........ggg..............###..##...
      .........gg....##.........###..##...
      .........gg...###.........###..##...
      ........ggg...###.........###..##...
      ........gg...###..........###..##...
      ........#######...........###..##...
      ......#########...........###..##...
   16 ....###########...........###..##...
      ....###########...........###..##...
      ....###########...........###..##...
      ....#######...............###..##...
      ....#######...............###..##...
      ....#######...............###..##...
      ....#######..........###S####..#####
      ....#######..........#######...#####
    8 ..##################################
      ..##################################
      ..##################################
      ..###...############################
      ....................................
      ....................................
      ....................................
      ....................................
    0 ....................................
            |               |             
            -32
      (Z across, Y up; one character = 1 px; markers drawn over the section)
```

```text
rover SIDE (seen from port, nose left): Z across, Y up
      ...................===..............
      ...............**..===..............
      .......###########.===..............
   32 .......###########===##.............
      .......##gggggg###===##.............
      ......##ggggggg###===##.............
      ......##gggggEg###.==##.............
   24 ......##gggggg####.==##.............
      .....############################...
      ....###############################.
      ....####################.##====.###.
   16 ...#########################=##=.##.
      ..*################################.
      ..*################################.
      ..*##########S#####################.
    8 ..#################################.
      .##################################.
      .###.###############################
      .......========.........========..##
    0 ........======......O....======.....
      ....................................
          |       |       |       |       
          -32             0
      (Z across, Y up; one character = 2 px; markers drawn over the hull)
```

```text
rover TOP (from above, nose up, starboard right): X across, Z down the page
  -40 ........................
      ........##.....##.......
      ......#############.....
      ......#############.....
  -32 .#####.################.
      .######################.
      .######################.
      .######################.
  -24 .######################.
      .######################.
      .######################.
      .######################.
  -16 .######################.
      .###########S##########.
      .######################.
      .######################.
   -8 .######################.
      .######################.
      ......############......
      ......############......
    0 ......######O#####......
      .######################.
      .######################.
      .######################.
    8 .######################.
      .######################.
      .######################.
      .######################.
   16 .######################.
      .######################.
      .######################.
      .######################.
   24 .######################.
      .######################.
      .######################.
      ..........#####.........
          |       |       |   
                  0
      (X across, Z (rows) down the page, nose at the top; one character = 2 px; markers drawn over the hull)
```

Legend: `#` body, `g` glass, `=` moving parts (wheels, mast), `*` lamps, `S` seat, `E` eye, `O` origin.

Parts and attachment points (delivery frame):

| Bone | Pivot (px) | Contents / rule |
|---|---|---|
| `body` | (0, 0, 0) | chassis, cab, hood, bumper with tow hooks, flat rear deck (Z −6..+28) with battery packs, bed rails, sample rack and canisters, tailgate (Z 27..28), rear step |
| `glass` | (0, 0, 0) | windshield + side windows |
| `steer_fl` (port front) → `wheel_fl` | (−17, 9, −18) | steering knuckle turns about Y (±20° max); wheel radius **9 px**, tyre 6–7 px wide (X −21..−14), spins about X |
| `steer_fr` → `wheel_fr` | (+17, 9, −18) | as above, starboard |
| `wheel_rl`, `wheel_rr` | (∓17, 9, +16) | rear wheels, spin only |
| `mast` → `mast_head`, `dish` (child of `body`) | mast base (−8, 22, 0); head +13 up; dish (−5..0, 28..33.5, ~0) tilted 35° | Scanner Mast upgrade; should be shown only when fitted (today always drawn) |
| `lights` | (0, 0, 0) | headlights (±5..±9, 11..14, −35..−34), tail lights (±7..±10, 11..13, 28..29), side markers (±20..±21, 16..18, −31.5..−30.5), roof beacon (−1..1, 35..36, −10..−8) |
| new: `susp_fl/fr/rl/rr` | above each wheel hub, e.g. (∓17, 16, −18) | optional per-wheel travel ±2 px (see animations); the wheel bones become children |
| new: `cargo_rack` | on the deck | Rover Cargo Rack upgrade crates (visibility) |
| new: `floodlight_bar` | roof front edge | Rover Floodlights upgrade (visibility) |

Charge port: port side (X −12..−11, Y 10.5..14.5, Z −3..+1); the Vehicle Charging Pad charges through it (synced
`CHARGING` > 0 while on a pad). Headlight beam origins (our code): (±7, 12.5, −35) px.

Entry and exit: right-click the rover to drive it; sneak-right-click from outside opens its cargo; holding an oxygen
canister or a power cell tops it up instead. Sneak to get out. Dismount order: port side 2.2 blocks from the centre
(`bbWidth/2 + 0.9`), starboard 2.2, ahead 3.0 (`nose + 0.7`), behind 2.6 (`tail + 0.7`), then port/starboard 3.2.
A port-side door matches the first exit point.

Direction: a sturdy, friendly expedition buggy: big chunky tyres with clear tread, a white cab with a wrap-around
windshield, an open rear deck full of sample gear. Keep the cab glass and sightlines exactly; improve the chassis,
wheels and deck detail.

<a id="starhaven:exosuit"></a>

### starhaven:exosuit

**Strider Exosuit** — a two-legged walking mech with a glazed cockpit; walks, jumps, mines with a drill arm.
Priority **medium**, status **needs_improvement** (106 boxes, 256 × 128 atlas).

| Field | Value |
|---|---|
| Entity id / class | `starhaven:exosuit`, `com.starhaven.vehicle.ExosuitEntity` (kind 1) |
| Hitbox | 1.6 wide × 3.0 tall blocks (25.6 × 48 px) |
| Current model extent | X ±16.5 (2.06 b, the legs), Y 0..47 (2.94 b), Z −29..+14 (2.69 b, drill tip to tanks) |
| Target envelope | Y 0..47, Z −19..+14 for the torso (arms may reach −29), X ±16.5 |
| Seat | S = (0, 18, −1) px (`EXOSUIT_UP` 1.125, `EXOSUIT_FORWARD` 0.0625) |
| First-person eye | E = (0, 34.32, −1); 3.1 px clearance, 31 % of the upper sphere |
| Third-person camera | 5.0 blocks |
| Movement | walk 0.17 b/tick, step 1.1 blocks, jump 0.42; battery 30,000 E; upgrades: Drill Arm, Jump Jets, Storage Pods, Thermal Plating, Exosuit Battery |
| Whole-body motion (existing) | walking sways the body: `riderRoll = sin(walkPhase)·2.5°·walkAmount`, `riderLift = |sin(walkPhase)|·0.07 b·walkAmount` |

Cockpit (a glazed head on the torso):

| Part | Value (px) |
|---|---|
| Cabin interior | X −8..+8, Y 16..41, Z −14..+4 |
| Floor / sill / roof | floor Y 13..16; sill **Y 27**; roof Y 41..43 |
| Windshield | sloped from the sill at Z −16 to the roof at Z −9, X ±9 |
| Side windows | X ±9..±10, Y 27..41, Z −9..+4 plus wedges |
| Side console | starboard X +5..+8, Y 16..20, Z −4..+4 |

```text
exosuit CABIN SECTION (slice |X - 0| <= 1, seen from port): Z across, Y up
      ............................
      ............................
      ..........................##
      ............############..##
      ..........##################
      ..........##################
      .........g##################
   40 .........gg.............####
      .........gg............#####
      ........ggg............#####
      ........gg.............#####
      .......ggg.............#####
      .......gg..............#####
      .......gg..........E...#####
      ......gg...............#####
   32 ......gg.............#######
      .....gg...##.........#######
      .....gg..###.........#######
      ....ggg..###.........#######
      ....gg..###..........#######
      ....######...........#######
      ....######...........#######
      ....######...........#######
   24 ..########...........#######
      ..#####..............#######
      ..#####..............#######
      .######..............#######
      .######..............#######
      .######..............#######
      .######.........###S########
      .######.........#######.####
   16 ..##########################
      ..########################..
      ..########################..
      ...#######################..
      ...#####################....
      ...#####################....
      ......##################....
      ............................
    8 ............................
          |               |       
                          0
      (Z across, Y up; one character = 1 px; markers drawn over the section)
```

```text
exosuit SIDE (seen from port, nose left): Z across, Y up
   48 ........................
      ...................##...
      ............######.##...
      ...........###########..
   40 ..........#############.
      ..........##ggggg#######
      .........##gggggg#######
      .........##ggggEg#######
   32 .........#####gg########
      ........######gg########
      ........################
      ........################
   24 .......#################
      .......#################
      ..====##################
      .=====#########S########
   16 .=====################..
      ...===.############=....
      .......############=....
      .......###########==....
    8 ...............=====....
      ...............====.....
      ..............=====.....
      ...........========.....
    0 ...........=====O===....
      .................===....
      ........................
      |       |       |       
      -32             0
      (Z across, Y up; one character = 2 px; markers drawn over the hull)
```

```text
exosuit TOP (from above, nose up, starboard right): X across, Z down the page
  -32 ....................
      ................=...
      ..===..........==...
      ..===..........===..
  -24 ..===..........===..
      ..====.........===..
      ..====.#######.===..
      ..===.#########===..
  -16 ..==############==..
      ..=*############*=..
      ..=###############=.
      ..=###############=.
   -8 ..=###############=.
      ..=###############=.
      ..===###########===.
      ..===#####S#####===.
    0 .====#####O#####===.
      .====###########===.
      ..===###########===.
      ..===##########====.
    8 .....##########.....
      .....##########.....
      ......########......
      ......########......
        |       |       | 
                0
      (X across, Z (rows) down the page, nose at the top; one character = 2 px; markers drawn over the hull)
```

Legend: `=` legs and arms. (The side view shows the near, port leg and arm.)

Parts (pivots in the delivery frame; child pivots relative to the parent):

| Bone | Pivot | Rest pose | Contents |
|---|---|---|---|
| `torso` | (0, 0, 0) | — | cockpit pod, chin sensor, keel, backpack (X ±8.5, Y 16..41, Z 5..11) with twin tanks (Z 11..14), radiator fins, sensor head and antenna on top, shoulders |
| `glass` | (0, 0, 0) | — | windshield, side windows |
| `leg_l` (port) → `knee_l` → `foot_l` | hip (−12.5, 23.785, −1); knee 12 px down the thigh; ankle 12 px down the shin | thigh angled **30° back** (knee behind the hip), shin angled **30° forward** (60° knee bend), foot level | hip drum, thigh with ram and hose, knee drum, calf/shin strut, ankle drum, foot plate X −16..−9, Z −8..+4 with two toes (Z −10..−8) and a heel (Z 4..6) |
| `leg_r` (starboard) | (+12.5, 23.785, −1) | mirrored | |
| `arm_l` (port) → `forearm_l` → `claw_top`, `claw_bottom` | shoulder (−12.5, 28.5, −8.5); elbow 9 px down; claw jaws at (0, ±1.5, −11) from the elbow | upper arm hangs 10° forward, forearm points forward; jaws open ±12° | shoulder drum, upper arm, ram, elbow, forearm, wrist, two claw fingers |
| `arm_r` (starboard) → `forearm_r` → `drill_bit` | (+12.5, 28.5, −8.5); drill bit at (0, 0, −11) from the elbow | as above | drill motor and a 4-part conical bit spinning about its own Z axis (tip at Z ≈ −29) |
| `lights` | (0, 0, 0) | — | shoulder lamps (±10.5..±13.5, 28..31, −13..−12); beam origins (±12, 29.4, −13.6) |
| new: `jets_l`, `jets_r` | on the backpack sides, e.g. (∓9, 20, 8) | — | Jump Jets upgrade nozzles (visibility + flame) |
| new: `pods_l`, `pods_r` | backpack sides | — | Storage Pods upgrade (visibility) |
| new: `hand_r` | at the starboard elbow, like `drill_bit` | — | a plain gripper hand shown on `forearm_r` while no Drill Arm upgrade is fitted (the drill bit is hidden then) |
| new: `thermal_plating` | (0, 0, 0) | — | extra heat-shield plates over the torso and legs, shown only with the Thermal Plating upgrade (visibility) |

Entry and exit: right-click to climb in; sneak to get out. Dismount order: port 1.7 blocks, starboard 1.7, ahead 1.9,
behind 1.6, port/starboard 2.7.

Direction: a friendly, purposeful walker (not a war machine): a white glazed pod on two backward-kneed legs, tool
arms with a claw (port) and a drill (starboard), a backpack with tanks. Legs and arms must keep clear of the view
cones in every walking pose.

<a id="starhaven:selkie_submersible"></a>

### starhaven:selkie_submersible

**Selkie Submersible** — a one-person bubble-canopy submarine for Europa's ocean and other seas. Priority
**medium**, status **needs_improvement** (94 boxes, 256 × 256 atlas).

| Field | Value |
|---|---|
| Entity id / class | `starhaven:selkie_submersible`, `com.starhaven.vehicle.SubmersibleEntity` (kind 2) |
| Hitbox | 2.4 wide × 1.9 tall blocks (38.4 × 30.4 px) |
| Current model extent | X ±19.5 (2.44 b), Y 0..31.2 (1.95 b), Z −41..+31 (4.5 b) |
| Seat | S = (0, 6, −20) px (`SUBMARINE_UP` 0.375, `SUBMARINE_FORWARD` 1.25) |
| First-person eye | E = (0, 22.32, −20); 3.9 px clearance, **70 %** of the upper sphere visible (a near-spherical bubble) |
| Third-person camera | 6.0 blocks |
| Movement | 0.2 b/tick (×1.15 Efficient Thrusters), turns toward the look direction (12° deadzone, 4.5°/tick), climbs/dives along the look pitch (8° deadzone); floats up 0.05 b/tick with an empty battery; out of water it cannot move. The hull stays level (no body pitch today). Battery 40,000 E, cabin air 40 minutes. |

Cockpit (glass bubble at the bow):

| Part | Value (px) |
|---|---|
| Cabin interior | X −10..+10, Y 4..29, Z −35..−15 |
| Bubble (glass, 21 boxes) | outer X ±11, from the sill Y 9 to the crown Y 30, Z −36..−14, rounded with a 5 px bevel (front, brow, cheeks, shoulders and 12 corner steps) |
| Collar | the bubble seats in a ring at Z −14..−12 (X ±12, Y 2..31) |
| Dashboard | X ±7, Y 9..11, Z −35..−32 (low, below the bubble); side console starboard X +6..+9, Y 4..8 |

```text
submarine CABIN SECTION (slice |X - 0| <= 1, seen from port): Z across, Y up
      ................................
   32 ................................
      ............................###.
      ...........ggggggggggggggggg###.
      ..........ggggggggggggggggg####.
      .........ggg...............##...
      ........ggg................#####
      .......ggg................######
      ......ggg.................######
   24 ......gg..................######
      ......gg..................######
      ......gg..............E...######
      ......gg..................######
      ......gg..................######
      ......gg................########
      ......gg................########
      ......gg................########
   16 ......gg................########
      ......gg................########
      ......gg..###...........########
      ......gg..###...........########
      ......gg.###............########
      ......g####.............########
      ......g####.............########
      .....######.............########
    8 .....######.............########
      .....######.............########
      .....######........###S#########
      .....######........#######.#####
      .....###########################
      .....###########################
      .....###########################
      .........#######............####
    0 ..........#####.............####
                |               |     
                -32
      (Z across, Y up; one character = 1 px; markers drawn over the section)
```

```text
submarine SIDE (seen from port, nose left): Z across, Y up
   32 .......................................
      ......ggggggggg##.......#..............
      .....ggggggggg###..##...#.....#####....
      ....gggggggggg######################...
   24 ....gggggggggg######################...
      ....ggggggggEg######################...
      ....gggggggggg#####################....
      ....ggggggggg########################..
   16 ....ggggggggg#########################.
      ....gg##ggggg#########################.
      ....g###ggggg#########################.
      ....###gggggg########################..
    8 ...################################....
      .==#########S####################......
      .==###########################.........
      .==###########################.........
    0 .===.####......#######O####............
      .......................................
            |       |       |       |       |
            -32             0               32
      (Z across, Y up; one character = 2 px; markers drawn over the hull)
```

```text
submarine TOP (from above, nose up, starboard right): X across, Z down the page
      ......................
      ................==....
  -40 ................==....
      .....############=....
      .....############=....
      .....############=....
  -32 .....############=....
      .....############.....
      .....############.....
      .....############.....
  -24 .....############.....
      .....############.....
      .....######S#####.....
      .....############.....
  -16 .....############.....
      .....#############....
      .....#############....
      ......###########.....
   -8 ......###########.....
      ......###########.....
      ..##..###########.##..
      .*###.##############*.
    0 .####.#####O#########.
      .####################.
      .####################.
      .####################.
    8 .####################.
      .####################.
      .####################.
      .####################.
   16 .####################.
      .####################.
      ......##########......
      .......########.......
   24 .......########.......
      ........######........
      ........######........
      .........####.........
   32 ......................
         |       |       |  
                 0
      (X across, Z (rows) down the page, nose at the top; one character = 2 px; markers drawn over the hull)
```

Parts:

| Bone | Pivot (px) | Contents |
|---|---|---|
| `body` | (0, 0, 0) | collar, pressure hull aft of the bubble, keel, tail with fins, stern cap, sonar base and dome, hatch handle, antenna, two side pylons with thruster pods and ducts (X ±11.5..±19.5, Y 9..17, Z 12..19) |
| `body` → `sample_arm` | (+11.5, 5.5, −33) (starboard chin) | shoulder, upper arm, elbow, forearm, claw (static today) |
| `glass` | (0, 0, 0) | the bubble |
| `propeller_left` (port) | (−15.5, 13, 16) | hub, cap, two crossed blades (span 5 px) spinning about Z inside the port duct |
| `propeller_right` (starboard) | (+15.5, 13, 16) | counter-rotating |
| `lights` | (0, 0, 0) | headlights (±5..±9, 4..8, −38..−37), nav lamps on the pod noses (±17.5..±18.5, 12.5..13.5, −1..0; red port, green starboard), stern light (−1..1, 13.5..15.5, 30..31); beam origins (±7, 6, −38) |
| new: `cargo_pod` | under the keel | Sub Cargo Pod upgrade (visibility) |
| new: `floodlights` | bubble collar | Sub Floodlights upgrade (visibility) |

Entry and exit: right-click to board (on land or afloat); sneak to leave. Dismount order: port 2.1 blocks, starboard
2.1, ahead 3.3, behind 2.6, port/starboard 3.1; under water a spot with the head in air wins, else any free water.

Direction: a small, round, friendly deep-sea pod: huge glass bubble, white hull, orange accents for visibility
under water, two ducted thrusters, a sample arm. The bubble's clear view is the whole point: keep it as is.

<a id="starhaven:jetpack"></a>

### starhaven:jetpack

**Jetpack (worn)** — the suit module that lifts the player while jump is held. Today it has only a 16 × 16 item
icon (`assets/starhaven/textures/item/jetpack.png`): **nothing is drawn on the player**. Priority **medium**,
status **needs_new** (worn model).

| Field | Value |
|---|---|
| Item id | `starhaven:jetpack` (a suit module, `ModItems.JETPACK`; class `com.starhaven.explore.Jetpack`) |
| Fitted to | the spacesuit chestplate, or any sealed chestplate (modules live in the chestplate; three at most). `Suits.has(player, "jetpack")` tells whether it is fitted. |
| Behaviour | hold jump in the air: thrust pushes **up only** (no free flight), up to 0.28 b/tick; 600 ticks (30 s) of propellant stored on the chestplate (data component `starhaven:jetpack_fuel`), +200 per Fuel Canister. Not in water, not while riding. |
| Existing effects | while thrusting: a vanilla flame particle every 4 ticks at the player's feet + 0.6 blocks, sound `starhaven:exosuit.jets` (pitch 1.4) every 8 ticks. Thrust is decided on the local client and reported to the server in 10-tick batches; **other players currently see no thrust** (needs a broadcast flag, see animations). |
| Attach to | the player model's `body` bone (so it follows crouching and swimming poses) |
| Player body in the delivery frame | body cube X −4..+4, Y 12..24 above the feet, Z −2..+2 (front at −Z); the chestplate armour layer is inflated by 1 px (to Z +3) |
| Size budget | 10 wide × 13 tall × 5 deep px: X −5..+5, **Z +3..+8** (behind the armour layer, never touching it), Y 10..23; two nozzles at the bottom, exits at Y ≈ 10, X ±3, pointing down |
| Bones | `jetpack` (pivot (0, 24, 0), the body pivot) → `nozzle_l`, `nozzle_r` (pivot at each nozzle exit), `flame_l`, `flame_r` (emissive, pivot at the nozzle exit, length along −Y, scaled by thrust) |
| Textures | `jetpack/jetpack_worn.png` (64 × 32, box UV; installed as `textures/entity/jetpack.png`), `jetpack/jetpack_worn_thrust.png` (emissive layer on the same UV: flame, nozzle glow and a small fuel gauge on the side) |
| Must not | cover the helmet or backpack-less armour silhouette from the front; exceed the shoulder line (X ±5); clip into elytra (not wearable together: the chest slot holds one item) |

Direction: compact twin-nozzle pack in the white/teal suit style with orange fuel tank caps and a 3-segment fuel
gauge; flames short, warm white core to orange (`fff1c8 → f9b35f → f08a24`).

#### Item icon

The inventory icon stays a flat 16 × 16 item (`item_flat` rules of TECHNICAL_STANDARDS §7), delivered with the worn
model as `jetpack/jetpack.png`. Today: `assets/starhaven/models/item/jetpack.json` (parent
`minecraft:item/generated`) with `assets/starhaven/textures/item/jetpack.png` from
`tools/art/generate_textures_stage3.py`; stack size 16; no dynamic states (the fuel shows on the HUD gauge).
Icon direction: a compact twin-nozzle pack, white with orange nozzles, readable at 16 px. Preview:
`jetpack/jetpack_preview.png` (the worn pack on a player from behind and from the side, flames on).
