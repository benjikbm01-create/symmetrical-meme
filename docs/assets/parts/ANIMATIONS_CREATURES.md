# Creature animations — parts, pivots, clips (public wildlife)

Companion to `docs/assets/CREATURE_SPECIFICATIONS.md`. For every one of the 42 wildlife species: the current part
tree with pivots, which groups the game animates on which axes and from which input, the clips the new asset must
provide (name, groups, trigger, loop rule, duration) and the current formulas verbatim (authoritative). Ruin
creatures are not in this file (spoiler spec).

## How to read the sections

- **Space.** Pixels; x = left, -y = up (y = 0 = feet), -z = forward. "pivot" is relative to the parent group, "abs"
  is in model space (sum of the chain). Rest rotations are in degrees (Java applies Z, then Y, then X).
- **Axes.** `xRot` = pitch (nose/limb up-down), `yRot` = yaw (left-right swing), `zRot` = roll; `xScale`/`yScale` =
  squash and stretch (bells). Values in the code are radians added to the rest pose every frame.
- **Drivers.** `locomotion` = `swimPhase`/`swimAmount` (the walk/swim/flap cycle); `turn` = `bend`; `display` =
  synced DISPLAY; `rest` = synced REST; `idle` = the free-running `age` clock. `phase(e, partial)` etc. are the
  interpolated inputs of the shared table in the spec file.
- **Cycle length.** `swimPhase` advances `idleBeat + beat*amount` radians per tick, so one cycle is
  `2*pi/(idleBeat + beat*amount)` ticks; age sways of `sin(age*f)` repeat every `2*pi/f` ticks. Durations below are
  rounded ticks (20 ticks = 1 s).
- **Loop rules.** `loop` clips repeat, blended by `swimAmount` (locomotion) or always on (idle). `hold while on`
  clips ease in while the synced value rises, hold, and ease out when it falls (blend weight = the smoothed value).
  `additive` clips are layered on top (turn bend). `once` clips play from a trigger (hurt, death, strike).
- **Blockbench.** Name each animation exactly as the clip; set loop mode to match; key the groups listed. Extra
  groups may be animated if they are new parts you add.
- **NEW** marks clips that need a small integration step (an entity event for strikes; the optional hurt/death clips
  read vanilla `hurtTime`/`deathTime`, which need no new sync).

## Europa (Sol system, sub-surface ocean under the ice) — 5 species

### starhaven:frostglint

Frostglint — animator `Frostglint` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Frostglint: a quick tail beat (tail and fin lag behind the body), fluttering pectorals.

Inputs: idleBeat 0.25, beat 0.95 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.35 rad/tick = 18.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=6 (torso, head, jaw, lure, dorsal, anal_fin)
  fin_left  pivot=[1.5, 1, -1.5] abs=[1.5, -2, -1.5] rest-rot(deg)=[0, -35, 12]  boxes=1 (pectoral)
  fin_right  pivot=[-1.5, 1, -1.5] abs=[-1.5, -2, -1.5] rest-rot(deg)=[0, 35, -12]  boxes=1 (pectoral_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -3, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `fin_left` | [1.5, -2, -1.5] | zRot | idle |
| `fin_right` | [-1.5, -2, -1.5] | zRot | idle |
| `tail` | [0, -3, 3] | yRot | locomotion, turn |
| `tail_fin` | [0, -3, 5] | yRot | locomotion, turn |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_right`, `tail`, `tail_fin` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail`, `tail_fin` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Frostglint implements CreatureModel.Animator {
    private final ModelPart body, tail, tailFin, finL, finR;

    public Frostglint(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        tailFin = tail.getChild("tail_fin");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        body.yRot += -0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f) + b * 0.35f;
        tailFin.yRot += 0.6f * a * Mth.sin(p - 1.8f) + b * 0.2f;
        finL.zRot += 0.3f * Mth.sin(age * 0.35f);
        finR.zRot -= 0.3f * Mth.sin(age * 0.35f);
    }
}
```

### starhaven:ventshell

Ventshell Grazer — animator `Ventshell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ventshell: a five-pair walking wave (swing + lift), sweeping feelers, a slowly flexing tail fan.

Inputs: idleBeat 0.04, beat 0.35 rad/tick; turn rate 5 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90, 0.09 rad/tick = 70, 0.11 rad/tick = 57.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=14 (underside, plate_1, plate_2, plate_3, plate_4, knob, knob_2, knob_3, spike, spike_2, spike_3, spike_4, spike_5, spike_6)
  head  pivot=[0, 0, -9] abs=[0, -4, -9]  boxes=3 (head_shield, brow, mouthparts)
    antenna_left  pivot=[3, -0.5, -4] abs=[3, -4.5, -13] rest-rot(deg)=[-12, -28, 0]  boxes=1 (feeler)
    antenna_right  pivot=[-3, -0.5, -4] abs=[-3, -4.5, -13] rest-rot(deg)=[-12, 28, 0]  boxes=1 (feeler_2)
  tail  pivot=[0, 0, 8] abs=[0, -4, 8]  boxes=1 (tail_plate)
    tail_fan  pivot=[0, 0, 3] abs=[0, -4, 11]  boxes=1 (fan)
  leg_l0  pivot=[5, 1.5, -6] abs=[5, -2.5, -6] rest-rot(deg)=[0, -15, 15]  boxes=1 (leg_upper)
    foot_l0  pivot=[4, 0, 0] abs=[9, -2.5, -6] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower)
  leg_r0  pivot=[-5, 1.5, -6] abs=[-5, -2.5, -6] rest-rot(deg)=[0, 15, -15]  boxes=1 (leg_upper_2)
    foot_r0  pivot=[-4, 0, 0] abs=[-9, -2.5, -6] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_2)
  leg_l1  pivot=[5, 1.5, -3] abs=[5, -2.5, -3] rest-rot(deg)=[0, -7.5, 15]  boxes=1 (leg_upper_3)
    foot_l1  pivot=[4, 0, 0] abs=[9, -2.5, -3] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_3)
  leg_r1  pivot=[-5, 1.5, -3] abs=[-5, -2.5, -3] rest-rot(deg)=[0, 7.5, -15]  boxes=1 (leg_upper_4)
    foot_r1  pivot=[-4, 0, 0] abs=[-9, -2.5, -3] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_4)
  leg_l2  pivot=[5, 1.5, 0] abs=[5, -2.5, 0] rest-rot(deg)=[0, 0, 15]  boxes=1 (leg_upper_5)
    foot_l2  pivot=[4, 0, 0] abs=[9, -2.5, 0] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_5)
  leg_r2  pivot=[-5, 1.5, 0] abs=[-5, -2.5, 0] rest-rot(deg)=[0, 0, -15]  boxes=1 (leg_upper_6)
    foot_r2  pivot=[-4, 0, 0] abs=[-9, -2.5, 0] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_6)
  leg_l3  pivot=[5, 1.5, 3] abs=[5, -2.5, 3] rest-rot(deg)=[0, 7.5, 15]  boxes=1 (leg_upper_7)
    foot_l3  pivot=[4, 0, 0] abs=[9, -2.5, 3] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_7)
  leg_r3  pivot=[-5, 1.5, 3] abs=[-5, -2.5, 3] rest-rot(deg)=[0, -7.5, -15]  boxes=1 (leg_upper_8)
    foot_r3  pivot=[-4, 0, 0] abs=[-9, -2.5, 3] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_8)
  leg_l4  pivot=[5, 1.5, 6] abs=[5, -2.5, 6] rest-rot(deg)=[0, 15, 15]  boxes=1 (leg_upper_9)
    foot_l4  pivot=[4, 0, 0] abs=[9, -2.5, 6] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_9)
  leg_r4  pivot=[-5, 1.5, 6] abs=[-5, -2.5, 6] rest-rot(deg)=[0, -15, -15]  boxes=1 (leg_upper_10)
    foot_r4  pivot=[-4, 0, 0] abs=[-9, -2.5, 6] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_10)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `antenna_left` | [3, -4.5, -13] | xRot, yRot | idle |
| `antenna_right` | [-3, -4.5, -13] | xRot, yRot | idle |
| `tail_fan` | [0, -4, 11] | xRot | idle, locomotion |
| `leg_l0` | [5, -2.5, -6] | yRot, zRot | idle, locomotion |
| `leg_r0` | [-5, -2.5, -6] | yRot, zRot | idle, locomotion |
| `leg_l1` | [5, -2.5, -3] | yRot, zRot | idle, locomotion |
| `leg_r1` | [-5, -2.5, -3] | yRot, zRot | idle, locomotion |
| `leg_l2` | [5, -2.5, 0] | yRot, zRot | idle, locomotion |
| `leg_r2` | [-5, -2.5, 0] | yRot, zRot | idle, locomotion |
| `leg_l3` | [5, -2.5, 3] | yRot, zRot | idle, locomotion |
| `leg_r3` | [-5, -2.5, 3] | yRot, zRot | idle, locomotion |
| `leg_l4` | [5, -2.5, 6] | yRot, zRot | idle, locomotion |
| `leg_r4` | [-5, -2.5, 6] | yRot, zRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `antenna_left`, `antenna_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 16 ticks at amount 1 (2*pi/(0.04+0.35)) |
| `walk_fast` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ventshell implements CreatureModel.Animator {
    private final ModelPart antL, antR, fan;
    private final ModelPart[] legL = new ModelPart[5], legR = new ModelPart[5];

    public Ventshell(ModelPart root) {
        ModelPart body = root.getChild("body");
        ModelPart head = body.getChild("head");
        antL = head.getChild("antenna_left");
        antR = head.getChild("antenna_right");
        fan = body.getChild("tail").getChild("tail_fan");
        for (int i = 0; i < 5; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial));
        antL.xRot += 0.08f * Mth.sin(age * 0.11f);
        antL.yRot += 0.15f * Mth.sin(age * 0.07f);
        antR.xRot += 0.08f * Mth.sin(age * 0.11f + 1.3f);
        antR.yRot -= 0.15f * Mth.sin(age * 0.07f + 0.6f);
        fan.xRot += 0.12f * Mth.sin(age * 0.09f) + 0.25f * a * Mth.sin(p * 2);
        for (int i = 0; i < 5; i++) {
            float q = p + i * 1.1f, idle = 0.04f * Mth.sin(age * 0.05f + i);
            legL[i].yRot += 0.45f * a * Mth.sin(q) + idle;
            legL[i].zRot += -0.25f * a * Math.max(0, Mth.cos(q));
            legR[i].yRot += 0.45f * a * Mth.sin(q + Mth.PI) - idle;
            legR[i].zRot += 0.25f * a * Math.max(0, Mth.cos(q + Mth.PI));
        }
    }
}
```

### starhaven:lantern_bell

Lantern Bell — animator `LanternBell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Lantern Bell: the bell contracts and relaxes (rim flaps flare, the bell squeezes), arms and tentacles trail.

Inputs: idleBeat 0.07, beat 0.14 rad/tick; turn rate 3 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.04 rad/tick = 157, 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
bell  pivot=[0, -22, 0] abs=[0, -22, 0]  boxes=5 (crown, dome, skirt, core, core_stem)
  flap_front  pivot=[0, 2, -6] abs=[0, -20, -6]  boxes=1 (flap)
  flap_back  pivot=[0, 2, 6] abs=[0, -20, 6]  boxes=1 (flap_2)
  flap_left  pivot=[6, 2, 0] abs=[6, -20, 0]  boxes=1 (flap_3)
  flap_right  pivot=[-6, 2, 0] abs=[-6, -20, 0]  boxes=1 (flap_4)
  arm_0  pivot=[1.5, 4, 1.5] abs=[1.5, -18, 1.5] rest-rot(deg)=[0, 45, 0]  boxes=1 (arm_frill)
    arm_0_2  pivot=[0, 5, 0] abs=[1.5, -13, 1.5]  boxes=1 (arm_frill_2)
  arm_1  pivot=[-1.5, 4, 1.5] abs=[-1.5, -18, 1.5] rest-rot(deg)=[0, -45, 0]  boxes=1 (arm_frill_3)
    arm_1_2  pivot=[0, 5, 0] abs=[-1.5, -13, 1.5]  boxes=1 (arm_frill_4)
  arm_2  pivot=[1.5, 4, -1.5] abs=[1.5, -18, -1.5] rest-rot(deg)=[0, -45, 0]  boxes=1 (arm_frill_5)
    arm_2_2  pivot=[0, 5, 0] abs=[1.5, -13, -1.5]  boxes=1 (arm_frill_6)
  arm_3  pivot=[-1.5, 4, -1.5] abs=[-1.5, -18, -1.5] rest-rot(deg)=[0, 45, 0]  boxes=1 (arm_frill_7)
    arm_3_2  pivot=[0, 5, 0] abs=[-1.5, -13, -1.5]  boxes=1 (arm_frill_8)
  tentacle_0  pivot=[5, 2, 0] abs=[5, -20, 0]  boxes=1 (strand)
    tentacle_0_2  pivot=[0, 5, 0] abs=[5, -15, 0]  boxes=1 (strand_2)
      tentacle_0_3  pivot=[0, 5, 0] abs=[5, -10, 0]  boxes=1 (strand_3)
  tentacle_1  pivot=[-5, 2, 0] abs=[-5, -20, 0]  boxes=1 (strand_4)
    tentacle_1_2  pivot=[0, 5, 0] abs=[-5, -15, 0]  boxes=1 (strand_5)
      tentacle_1_3  pivot=[0, 5, 0] abs=[-5, -10, 0]  boxes=1 (strand_6)
  tentacle_2  pivot=[0, 2, 5] abs=[0, -20, 5]  boxes=1 (strand_7)
    tentacle_2_2  pivot=[0, 5, 0] abs=[0, -15, 5]  boxes=1 (strand_8)
      tentacle_2_3  pivot=[0, 5, 0] abs=[0, -10, 5]  boxes=1 (strand_9)
  tentacle_3  pivot=[0, 2, -5] abs=[0, -20, -5]  boxes=1 (strand_10)
    tentacle_3_2  pivot=[0, 5, 0] abs=[0, -15, -5]  boxes=1 (strand_11)
      tentacle_3_3  pivot=[0, 5, 0] abs=[0, -10, -5]  boxes=1 (strand_12)
  tentacle_4  pivot=[4, 2, 4] abs=[4, -20, 4]  boxes=1 (strand_13)
    tentacle_4_2  pivot=[0, 5, 0] abs=[4, -15, 4]  boxes=1 (strand_14)
      tentacle_4_3  pivot=[0, 5, 0] abs=[4, -10, 4]  boxes=1 (strand_15)
  tentacle_5  pivot=[-4, 2, 4] abs=[-4, -20, 4]  boxes=1 (strand_16)
    tentacle_5_2  pivot=[0, 5, 0] abs=[-4, -15, 4]  boxes=1 (strand_17)
      tentacle_5_3  pivot=[0, 5, 0] abs=[-4, -10, 4]  boxes=1 (strand_18)
  tentacle_6  pivot=[4, 2, -4] abs=[4, -20, -4]  boxes=1 (strand_19)
    tentacle_6_2  pivot=[0, 5, 0] abs=[4, -15, -4]  boxes=1 (strand_20)
      tentacle_6_3  pivot=[0, 5, 0] abs=[4, -10, -4]  boxes=1 (strand_21)
  tentacle_7  pivot=[-4, 2, -4] abs=[-4, -20, -4]  boxes=1 (strand_22)
    tentacle_7_2  pivot=[0, 5, 0] abs=[-4, -15, -4]  boxes=1 (strand_23)
      tentacle_7_3  pivot=[0, 5, 0] abs=[-4, -10, -4]  boxes=1 (strand_24)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `bell` | [0, -22, 0] | xScale, yScale | locomotion |
| `flap_front` | [0, -20, -6] | xRot | locomotion |
| `flap_back` | [0, -20, 6] | xRot | locomotion |
| `flap_left` | [6, -20, 0] | zRot | locomotion |
| `flap_right` | [-6, -20, 0] | zRot | locomotion |
| `arm_0` | [1.5, -18, 1.5] | xRot | idle |
| `arm_0_2` | [1.5, -13, 1.5] | xRot | idle |
| `arm_1` | [-1.5, -18, 1.5] | xRot | idle |
| `arm_1_2` | [-1.5, -13, 1.5] | xRot | idle |
| `arm_2` | [1.5, -18, -1.5] | xRot | idle |
| `arm_2_2` | [1.5, -13, -1.5] | xRot | idle |
| `arm_3` | [-1.5, -18, -1.5] | xRot | idle |
| `arm_3_2` | [-1.5, -13, -1.5] | xRot | idle |
| `tentacle_0` | [5, -20, 0] | xRot, zRot | idle, locomotion |
| `tentacle_0_2` | [5, -15, 0] | xRot, zRot | idle, locomotion |
| `tentacle_0_3` | [5, -10, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1` | [-5, -20, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1_2` | [-5, -15, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1_3` | [-5, -10, 0] | xRot, zRot | idle, locomotion |
| `tentacle_2` | [0, -20, 5] | xRot, zRot | idle, locomotion |
| `tentacle_2_2` | [0, -15, 5] | xRot, zRot | idle, locomotion |
| `tentacle_2_3` | [0, -10, 5] | xRot, zRot | idle, locomotion |
| `tentacle_3` | [0, -20, -5] | xRot, zRot | idle, locomotion |
| `tentacle_3_2` | [0, -15, -5] | xRot, zRot | idle, locomotion |
| `tentacle_3_3` | [0, -10, -5] | xRot, zRot | idle, locomotion |
| `tentacle_4` | [4, -20, 4] | xRot, zRot | idle, locomotion |
| `tentacle_4_2` | [4, -15, 4] | xRot, zRot | idle, locomotion |
| `tentacle_4_3` | [4, -10, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5` | [-4, -20, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5_2` | [-4, -15, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5_3` | [-4, -10, 4] | xRot, zRot | idle, locomotion |
| `tentacle_6` | [4, -20, -4] | xRot, zRot | idle, locomotion |
| `tentacle_6_2` | [4, -15, -4] | xRot, zRot | idle, locomotion |
| `tentacle_6_3` | [4, -10, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7` | [-4, -20, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7_2` | [-4, -15, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7_3` | [-4, -10, -4] | xRot, zRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_0`, `arm_0_2`, `arm_1`, `arm_1_2`, `arm_2`, `arm_2_2`, `arm_3`, `arm_3_2`, `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | always (no movement); swimPhase advances at idleBeat 0.07 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 90 ticks) |
| `swim` | `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 30 ticks at amount 1 (2*pi/(0.07+0.14)) |
| `swim_fast` | `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 26 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class LanternBell implements CreatureModel.Animator {
    private final ModelPart bell, front, back, left, right;
    private final ModelPart[][] tentacles = new ModelPart[8][3];
    private final ModelPart[][] arms = new ModelPart[4][2];

    public LanternBell(ModelPart root) {
        bell = root.getChild("bell");
        front = bell.getChild("flap_front");
        back = bell.getChild("flap_back");
        left = bell.getChild("flap_left");
        right = bell.getChild("flap_right");
        for (int k = 0; k < 8; k++) {
            tentacles[k][0] = bell.getChild("tentacle_" + k);
            tentacles[k][1] = tentacles[k][0].getChild("tentacle_" + k + "_2");
            tentacles[k][2] = tentacles[k][1].getChild("tentacle_" + k + "_3");
        }
        for (int k = 0; k < 4; k++) {
            arms[k][0] = bell.getChild("arm_" + k);
            arms[k][1] = arms[k][0].getChild("arm_" + k + "_2");
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        float flare = 0.25f + 0.35f * pulse;
        front.xRot -= flare;
        back.xRot += flare;
        left.zRot -= flare;
        right.zRot += flare;
        bell.xScale = bell.zScale = 1 - 0.05f * pulse;
        bell.yScale = 1 + 0.04f * pulse;
        for (int k = 0; k < 8; k++) {
            float sway = 0.12f * Mth.sin(age * 0.05f + k * 0.9f);
            tentacles[k][0].xRot += sway - 0.1f * pulse;
            tentacles[k][0].zRot += 0.1f * Mth.cos(age * 0.04f + k);
            tentacles[k][1].xRot += sway * 1.4f;
            tentacles[k][2].xRot += sway * 1.8f;
        }
        for (int k = 0; k < 4; k++) {
            arms[k][0].xRot += 0.1f * Mth.sin(age * 0.06f + k);
            arms[k][1].xRot += 0.2f * Mth.sin(age * 0.06f + k - 0.7f);
        }
    }
}
```

### starhaven:ribbonjaw

Ribbonjaw — animator `Ribbonjaw` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ribbonjaw: a travelling wave down six segments to the tail vane; the jaw gapes while it warns.

Inputs: idleBeat 0.12, beat 0.5 rad/tick; turn rate 9 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.2 rad/tick = 31.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
head  pivot=[0, -5, -12] abs=[0, -5, -12]  boxes=7 (skull, snout, crest, fang, fang_2, teeth_up, teeth_up_2)
  frill_left  pivot=[3, -0.5, -1.5] abs=[3, -5.5, -13.5] rest-rot(deg)=[0, 35, 0]  boxes=1 (frill)
  frill_right  pivot=[-3, -0.5, -1.5] abs=[-3, -5.5, -13.5] rest-rot(deg)=[0, -35, 0]  boxes=1 (frill_2)
  jaw  pivot=[0, 1, -3] abs=[0, -4, -15]  boxes=4 (jaw_plate, chin, teeth_low, teeth_low_2)
seg_1  pivot=[0, -5, -12] abs=[0, -5, -12]  boxes=3 (trunk, dorsal_ribbon, ventral_ribbon)
  seg_2  pivot=[0, 0, 6] abs=[0, -5, -6]  boxes=3 (trunk_2, dorsal_ribbon_2, ventral_ribbon_2)
    seg_3  pivot=[0, 0, 6] abs=[0, -5, 0]  boxes=3 (trunk_3, dorsal_ribbon_3, ventral_ribbon_3)
      seg_4  pivot=[0, 0, 6] abs=[0, -5, 6]  boxes=3 (trunk_4, dorsal_ribbon_4, ventral_ribbon_4)
        seg_5  pivot=[0, 0, 6] abs=[0, -5, 12]  boxes=3 (trunk_5, dorsal_ribbon_5, ventral_ribbon_5)
          seg_6  pivot=[0, 0, 6] abs=[0, -5, 18]  boxes=3 (trunk_6, dorsal_ribbon_6, ventral_ribbon_6)
            tail_tip  pivot=[0, 0, 6] abs=[0, -5, 24]  boxes=1 (tail_vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -5, -12] | yRot | locomotion, turn |
| `frill_left` | [3, -5.5, -13.5] | yRot | display, idle |
| `frill_right` | [-3, -5.5, -13.5] | yRot | display, idle |
| `jaw` | [0, -4, -15] | xRot | display, idle |
| `seg_1` | [0, -5, -12] | yRot | locomotion, turn |
| `seg_2` | [0, -5, -6] | yRot | locomotion, turn |
| `seg_3` | [0, -5, 0] | yRot | locomotion, turn |
| `seg_4` | [0, -5, 6] | yRot | locomotion, turn |
| `seg_5` | [0, -5, 12] | yRot | locomotion, turn |
| `seg_6` | [0, -5, 18] | yRot | locomotion, turn |
| `tail_tip` | [0, -5, 24] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `frill_left`, `frill_right`, `head`, `jaw`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `swim` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `swim_fast` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `warn` | `frill_left`, `frill_right`, `jaw` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `frill_left`, `frill_right`, `jaw` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ribbonjaw implements CreatureModel.Animator {
    private final ModelPart head, jaw, frillL, frillR, tip;
    private final ModelPart[] segs = new ModelPart[6];

    public Ribbonjaw(ModelPart root) {
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        frillL = head.getChild("frill_left");
        frillR = head.getChild("frill_right");
        ModelPart p = root.getChild("seg_1");
        segs[0] = p;
        for (int k = 2; k <= 6; k++) {
            p = p.getChild("seg_" + k);
            segs[k - 1] = p;
        }
        tip = p.getChild("tail_tip");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.18f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        float gape = display(e, partial);
        head.yRot += 0.25f * a * Mth.sin(p + 0.6f) - b * 0.15f;
        jaw.xRot += gape * 0.45f + 0.04f * Mth.sin(age * 0.1f);
        frillL.yRot += 0.2f * Mth.sin(age * 0.2f) + gape * 0.4f;
        frillR.yRot -= 0.2f * Mth.sin(age * 0.2f) + gape * 0.4f;
        for (int k = 1; k <= 6; k++) {
            segs[k - 1].yRot += a * Mth.sin(p - k * 0.75f) * (k == 1 ? 0.7f : 1f) + b * 0.12f;
        }
        tip.yRot += 1.3f * a * Mth.sin(p - 7 * 0.75f);
    }
}
```

### starhaven:veilwhale

Veilwhale — animator `Veilwhale` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Veilwhale: a slow vertical body wave into the fluke, wing-like veil fins, the feeding gape.

Inputs: idleBeat 0.04, beat 0.09 rad/tick; turn rate 1.6 deg/tick; display = gape; rest = unused.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
head  pivot=[0, -15, -18] abs=[0, -15, -18]  boxes=8 (cranium_front, forehead, cranium, brow, snout, snout_tip, throat, combs)
  jaw  pivot=[0, 4, -5] abs=[0, -11, -23]  boxes=2 (jaw_plate, chin)
body  pivot=[0, -15, -18] abs=[0, -15, -18]  boxes=6 (torso, hump, belly, ridge, ridge_2, ridge_3)
  fin_left  pivot=[12, 3, 4] abs=[12, -12, -14] rest-rot(deg)=[0, 8, 16]  boxes=3 (fin_root, fin_bone, veil)
    fin_left_tip  pivot=[22, 0, 0] abs=[34, -12, -14]  boxes=1 (veil_tip)
      tip_bone  pivot=[0, 0, 0] abs=[34, -12, -14] rest-rot(deg)=[0, -22, 0]  boxes=1
  fin_right  pivot=[-12, 3, 4] abs=[-12, -12, -14] rest-rot(deg)=[0, -8, -16]  boxes=3 (fin_root_2, fin_bone_2, veil_2)
    fin_right_tip  pivot=[-22, 0, 0] abs=[-34, -12, -14]  boxes=1 (veil_tip_2)
      tip_bone_2  pivot=[0, 0, 0] abs=[-34, -12, -14] rest-rot(deg)=[0, 22, 0]  boxes=1
  tail_1  pivot=[0, 0, 8] abs=[0, -15, -10]  boxes=1 (tail_1_skin)
    rear_fin_left  pivot=[9, 4, 6] abs=[9, -11, -4] rest-rot(deg)=[0, 0, 10]  boxes=1 (rear_veil)
    rear_fin_right  pivot=[-9, 4, 6] abs=[-9, -11, -4] rest-rot(deg)=[0, 0, -10]  boxes=1 (rear_veil_2)
    tail_2  pivot=[0, 0, 16] abs=[0, -15, 6]  boxes=2 (tail_2_skin, tail_keel)
      tail_3  pivot=[0, 0, 14] abs=[0, -15, 20]  boxes=1 (tail_3_skin)
        flukes  pivot=[0, 0, 10] abs=[0, -15, 30]  boxes=2 (fluke_root, fluke)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -15, -18] | xRot | locomotion |
| `jaw` | [0, -11, -23] | xRot | display |
| `body` | [0, -15, -18] | xRot | locomotion |
| `fin_left` | [12, -12, -14] | zRot | locomotion |
| `fin_left_tip` | [34, -12, -14] | zRot | locomotion |
| `fin_right` | [-12, -12, -14] | zRot | locomotion |
| `fin_right_tip` | [-34, -12, -14] | zRot | locomotion |
| `tail_1` | [0, -15, -10] | xRot, yRot | locomotion, turn |
| `rear_fin_left` | [9, -11, -4] | zRot | locomotion |
| `rear_fin_right` | [-9, -11, -4] | zRot | locomotion |
| `tail_2` | [0, -15, 6] | xRot, yRot | locomotion, turn |
| `tail_3` | [0, -15, 20] | xRot | locomotion |
| `flukes` | [0, -15, 30] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 157 ticks (2*pi/idleBeat) |
| `swim` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 48 ticks at amount 1 (2*pi/(0.04+0.09)) |
| `swim_fast` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 42 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail_1`, `tail_2` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `gape` | `jaw` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Veilwhale implements CreatureModel.Animator {
    private final ModelPart head, jaw, body, finL, finR, tipL, tipR, rearL, rearR, t1, t2, t3, flukes;

    public Veilwhale(ModelPart root) {
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        body = root.getChild("body");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
        tipL = finL.getChild("fin_left_tip");
        tipR = finR.getChild("fin_right_tip");
        t1 = body.getChild("tail_1");
        rearL = t1.getChild("rear_fin_left");
        rearR = t1.getChild("rear_fin_right");
        t2 = t1.getChild("tail_2");
        t3 = t2.getChild("tail_3");
        flukes = t3.getChild("flukes");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.06f + 0.05f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        head.xRot += 0.3f * a * Mth.sin(p + 0.8f);
        body.xRot += 0.25f * a * Mth.sin(p);
        jaw.xRot += 0.38f * display(e, partial);
        t1.xRot += a * Mth.sin(p - 0.9f);
        t2.xRot += 1.4f * a * Mth.sin(p - 1.8f);
        t3.xRot += 1.8f * a * Mth.sin(p - 2.7f);
        flukes.xRot += 2.4f * a * Mth.sin(p - 3.6f);
        t1.yRot += b * 0.12f;
        t2.yRot += b * 0.12f;
        float flap = 0.22f * Mth.sin(p * 0.5f);
        finL.zRot += flap;
        finR.zRot -= flap;
        tipL.zRot += 0.6f * Mth.sin(p * 0.5f - 0.8f);
        tipR.zRot -= 0.6f * Mth.sin(p * 0.5f - 0.8f);
        rearL.zRot += 0.3f * Mth.sin(p * 0.5f - 1.2f);
        rearR.zRot -= 0.3f * Mth.sin(p * 0.5f - 1.2f);
    }
}
```

## Halcyon system (Viridia, Neridia, Aetheris, Vulkar) — 12 species

### starhaven:mossback

Mossback — animator `Mossback` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Mossback: a tripod gait over three leg pairs (shins lift on the swing), body sway, grazing drops the neck.

Inputs: idleBeat 0.03, beat 0.5 rad/tick; turn rate 10 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90, 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -14, 0] abs=[0, -14, 0]  boxes=7 (torso, belly, moss, plate, plate_2, plate_3, rump)
  neck  pivot=[0, -2, -9] abs=[0, -16, -9] rest-rot(deg)=[-22, 0, 0]  boxes=1 (neck_skin)
    head  pivot=[0, 0, -8] abs=[0, -16, -17] rest-rot(deg)=[38, 0, 0]  boxes=2 (skull, muzzle)
      frill_left  pivot=[3.5, -2, -2] abs=[3.5, -18, -19] rest-rot(deg)=[-10, -35, 0]  boxes=1 (frill)
      frill_right  pivot=[-3.5, -2, -2] abs=[-3.5, -18, -19] rest-rot(deg)=[-10, 35, 0]  boxes=1 (frill_2)
  tail  pivot=[0, -2, 13] abs=[0, -16, 13] rest-rot(deg)=[-35, 0, 0]  boxes=1 (tail_skin)
    tail_tip  pivot=[0, 0, 7] abs=[0, -16, 20]  boxes=1 (tuft)
  leg_l0  pivot=[4.5, 5, -7] abs=[4.5, -9, -7]  boxes=1 (thigh)
    shin_l0  pivot=[0, 5, 0] abs=[4.5, -4, -7]  boxes=2 (shin, pad)
  leg_r0  pivot=[-4.5, 5, -7] abs=[-4.5, -9, -7]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 5, 0] abs=[-4.5, -4, -7]  boxes=2 (shin_2, pad_2)
  leg_l1  pivot=[4.5, 5, 0] abs=[4.5, -9, 0]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 5, 0] abs=[4.5, -4, 0]  boxes=2 (shin_3, pad_3)
  leg_r1  pivot=[-4.5, 5, 0] abs=[-4.5, -9, 0]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 5, 0] abs=[-4.5, -4, 0]  boxes=2 (shin_4, pad_4)
  leg_l2  pivot=[4.5, 5, 7] abs=[4.5, -9, 7]  boxes=1 (thigh_5)
    shin_l2  pivot=[0, 5, 0] abs=[4.5, -4, 7]  boxes=2 (shin_5, pad_5)
  leg_r2  pivot=[-4.5, 5, 7] abs=[-4.5, -9, 7]  boxes=1 (thigh_6)
    shin_r2  pivot=[0, 5, 0] abs=[-4.5, -4, 7]  boxes=2 (shin_6, pad_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -14, 0] | zRot | locomotion |
| `neck` | [0, -16, -9] | xRot | display, idle |
| `head` | [0, -16, -17] | xRot | display, locomotion |
| `frill_left` | [3.5, -18, -19] | yRot | idle |
| `frill_right` | [-3.5, -18, -19] | yRot | idle |
| `tail` | [0, -16, 13] | yRot | idle |
| `tail_tip` | [0, -16, 20] | yRot | idle |
| `leg_l0` | [4.5, -9, -7] | xRot | locomotion |
| `shin_l0` | [4.5, -4, -7] | xRot | locomotion |
| `leg_r0` | [-4.5, -9, -7] | xRot | locomotion |
| `shin_r0` | [-4.5, -4, -7] | xRot | locomotion |
| `leg_l1` | [4.5, -9, 0] | xRot | locomotion |
| `shin_l1` | [4.5, -4, 0] | xRot | locomotion |
| `leg_r1` | [-4.5, -9, 0] | xRot | locomotion |
| `shin_r1` | [-4.5, -4, 0] | xRot | locomotion |
| `leg_l2` | [4.5, -9, 7] | xRot | locomotion |
| `shin_l2` | [4.5, -4, 7] | xRot | locomotion |
| `leg_r2` | [-4.5, -9, 7] | xRot | locomotion |
| `shin_r2` | [-4.5, -4, 7] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `frill_left`, `frill_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `neck`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Mossback implements CreatureModel.Animator {
    private final ModelPart body, neck, head, frillL, frillR, tail, tailTip;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3], shinL = new ModelPart[3], shinR = new ModelPart[3];

    public Mossback(ModelPart root) {
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        frillL = head.getChild("frill_left");
        frillR = head.getChild("frill_right");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.05f * Mth.sin(age * 0.05f) + 0.85f * graze;
        head.xRot += 0.3f * graze + 0.08f * a * Mth.sin(p * 2);
        tail.yRot += 0.25f * Mth.sin(age * 0.07f);
        tailTip.yRot += 0.35f * Mth.sin(age * 0.07f - 0.8f);
        frillL.yRot += 0.15f * Mth.sin(age * 0.09f);
        frillR.yRot -= 0.15f * Mth.sin(age * 0.09f);
        body.zRot += 0.03f * a * Mth.sin(p);
        for (int i = 0; i < 3; i++) {
            float offL = (i % 2 == 0) ? 0 : Mth.PI, offR = (i % 2 == 0) ? Mth.PI : 0;     // tripod gait
            legL[i].xRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.5f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

### starhaven:spore_crawler

Spore Crawler — animator `SporeCrawler` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Spore Crawler: a leg wave down four pairs; curling up tucks the legs under, folds the eyes back, lowers the face.

Inputs: idleBeat 0.05, beat 0.7 rad/tick; turn rate 8 deg/tick; display = feed; rest = curl.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=9 (skirt, shell, dome, crown, puff, puff_2, puff_3, puff_4, puff_5)
  head  pivot=[0, 1, -7] abs=[0, -3, -7]  boxes=1 (face)
    eye_left  pivot=[2, -1, -1] abs=[2, -4, -8] rest-rot(deg)=[-18, 0, 14]  boxes=2 (stalk, eye)
    eye_right  pivot=[-2, -1, -1] abs=[-2, -4, -8] rest-rot(deg)=[-18, 0, -14]  boxes=2 (stalk_2, eye_2)
  leg_l0  pivot=[5.5, 2.5, -4.5] abs=[5.5, -1.5, -4.5] rest-rot(deg)=[0, -20, 28]  boxes=1 (leg)
  leg_r0  pivot=[-5.5, 2.5, -4.5] abs=[-5.5, -1.5, -4.5] rest-rot(deg)=[0, 20, -28]  boxes=1 (leg_2)
  leg_l1  pivot=[5.5, 2.5, -1.5] abs=[5.5, -1.5, -1.5] rest-rot(deg)=[0, -8, 28]  boxes=1 (leg_3)
  leg_r1  pivot=[-5.5, 2.5, -1.5] abs=[-5.5, -1.5, -1.5] rest-rot(deg)=[0, 8, -28]  boxes=1 (leg_4)
  leg_l2  pivot=[5.5, 2.5, 1.5] abs=[5.5, -1.5, 1.5] rest-rot(deg)=[0, 4, 28]  boxes=1 (leg_5)
  leg_r2  pivot=[-5.5, 2.5, 1.5] abs=[-5.5, -1.5, 1.5] rest-rot(deg)=[0, -4, -28]  boxes=1 (leg_6)
  leg_l3  pivot=[5.5, 2.5, 4.5] abs=[5.5, -1.5, 4.5] rest-rot(deg)=[0, 16, 28]  boxes=1 (leg_7)
  leg_r3  pivot=[-5.5, 2.5, 4.5] abs=[-5.5, -1.5, 4.5] rest-rot(deg)=[0, -16, -28]  boxes=1 (leg_8)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -3, -7] | xRot | rest |
| `eye_left` | [2, -4, -8] | xRot | idle, rest |
| `eye_right` | [-2, -4, -8] | xRot | idle, rest |
| `leg_l0` | [5.5, -1.5, -4.5] | yRot, zRot | locomotion, rest |
| `leg_r0` | [-5.5, -1.5, -4.5] | yRot, zRot | locomotion, rest |
| `leg_l1` | [5.5, -1.5, -1.5] | yRot, zRot | locomotion, rest |
| `leg_r1` | [-5.5, -1.5, -1.5] | yRot, zRot | locomotion, rest |
| `leg_l2` | [5.5, -1.5, 1.5] | yRot, zRot | locomotion, rest |
| `leg_r2` | [-5.5, -1.5, 1.5] | yRot, zRot | locomotion, rest |
| `leg_l3` | [5.5, -1.5, 4.5] | yRot, zRot | locomotion, rest |
| `leg_r3` | [-5.5, -1.5, 4.5] | yRot, zRot | locomotion, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `eye_left`, `eye_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.05+0.70)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | `eye_left`, `eye_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SporeCrawler implements CreatureModel.Animator {
    private final ModelPart head, eyeL, eyeR;
    private final ModelPart[] legL = new ModelPart[4], legR = new ModelPart[4];

    public SporeCrawler(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        eyeL = head.getChild("eye_left");
        eyeR = head.getChild("eye_right");
        for (int i = 0; i < 4; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), rest = rest(e, partial);
        head.xRot += 0.5f * rest;
        eyeL.xRot += 0.1f * Mth.sin(age * 0.1f) - 1.4f * rest;
        eyeR.xRot += 0.1f * Mth.sin(age * 0.1f + 1.1f) - 1.4f * rest;
        for (int i = 0; i < 4; i++) {
            legL[i].yRot += 0.4f * a * Mth.sin(p + i * 1.2f);
            legL[i].zRot += 0.9f * rest;
            legR[i].yRot += 0.4f * a * Mth.sin(p + i * 1.2f + Mth.PI);
            legR[i].zRot -= 0.9f * rest;
        }
    }
}
```

### starhaven:parasol_glider

Parasol Glider — animator `ParasolGlider` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Parasol Glider: the membrane flexes as it glides; perched (hanging) it folds its wings around itself.

Inputs: idleBeat 0.08, beat 0.25 rad/tick; turn rate 9 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=5 (torso, head, snout, ear, ear_2)
  wing_left  pivot=[1.5, 0, 0] abs=[1.5, -3, 0]  boxes=2 (membrane, arm)
    wing_left_tip  pivot=[8, 0, 0] abs=[9.5, -3, 0]  boxes=1 (membrane_tip)
  wing_right  pivot=[-1.5, 0, 0] abs=[-1.5, -3, 0]  boxes=2 (membrane_2, arm_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-9.5, -3, 0]  boxes=1 (membrane_tip_2)
  tail  pivot=[0, 0, 4] abs=[0, -3, 4]  boxes=1 (tail_fur)
    tail_tip  pivot=[0, 0, 6] abs=[0, -3, 10]  boxes=1 (tuft)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1.5, -3, 0] | zRot | locomotion, rest |
| `wing_left_tip` | [9.5, -3, 0] | zRot | locomotion, rest |
| `wing_right` | [-1.5, -3, 0] | zRot | locomotion, rest |
| `wing_right_tip` | [-9.5, -3, 0] | zRot | locomotion, rest |
| `tail` | [0, -3, 4] | xRot, yRot | idle, rest |
| `tail_tip` | [0, -3, 10] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `tail_tip`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 19 ticks at amount 1 (2*pi/(0.08+0.25)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 17 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `tail`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class ParasolGlider implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail, tailTip;

    public ParasolGlider(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial);
        float flex = 0.12f * Mth.sin(p), tip = 0.2f * Mth.sin(p - 0.6f);
        wingL.zRot += flex - 1.3f * rest;
        wingR.zRot += -flex + 1.3f * rest;
        tipL.zRot += tip - 1.0f * rest;
        tipR.zRot += -tip + 1.0f * rest;
        tail.xRot += 0.4f * rest;
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
        tailTip.yRot += 0.25f * Mth.sin(age * 0.08f - 0.7f);
    }
}
```

### starhaven:glowmoth

Glowmoth — animator `Glowmoth` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Glowmoth: fast flapping, hindwings lagging; at rest the wings sweep back flat over the abdomen.

Inputs: idleBeat 0.5, beat 1.1 rad/tick; turn rate 16 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.15 rad/tick = 42.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (thorax, collar, head)
  abdomen  pivot=[0, 0, 1.5] abs=[0, -3, 1.5] rest-rot(deg)=[12, 0, 0]  boxes=1 (abdomen_body)
  antenna_left  pivot=[0.5, -1, -3.5] abs=[0.5, -4, -3.5] rest-rot(deg)=[-35, -25, 0]  boxes=1 (antenna)
  forewing_left  pivot=[1, -0.5, -1] abs=[1, -3.5, -1]  boxes=1 (forewing)
  hindwing_left  pivot=[1, -0.3, 0.5] abs=[1, -3.3, 0.5]  boxes=1 (hindwing)
  antenna_right  pivot=[-0.5, -1, -3.5] abs=[-0.5, -4, -3.5] rest-rot(deg)=[-35, 25, 0]  boxes=1 (antenna_2)
  forewing_right  pivot=[-1, -0.5, -1] abs=[-1, -3.5, -1]  boxes=1 (forewing_2)
  hindwing_right  pivot=[-1, -0.3, 0.5] abs=[-1, -3.3, 0.5]  boxes=1 (hindwing_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -3, 1.5] | xRot | idle |
| `antenna_left` | [0.5, -4, -3.5] | yRot | idle |
| `forewing_left` | [1, -3.5, -1] | yRot, zRot | locomotion, rest |
| `hindwing_left` | [1, -3.3, 0.5] | yRot, zRot | locomotion, rest |
| `antenna_right` | [-0.5, -4, -3.5] | yRot | idle |
| `forewing_right` | [-1, -3.5, -1] | yRot, zRot | locomotion, rest |
| `hindwing_right` | [-1, -3.3, 0.5] | yRot, zRot | locomotion, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `antenna_left`, `antenna_right`, `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | always (no movement); swimPhase advances at idleBeat 0.50 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 13 ticks) |
| `fly` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 4 ticks at amount 1 (2*pi/(0.50+1.10)) |
| `fly_fast` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Glowmoth implements CreatureModel.Animator {
    private final ModelPart foreL, foreR, hindL, hindR, antL, antR, abdomen;

    public Glowmoth(ModelPart root) {
        ModelPart body = root.getChild("body");
        foreL = body.getChild("forewing_left");
        foreR = body.getChild("forewing_right");
        hindL = body.getChild("hindwing_left");
        hindR = body.getChild("hindwing_right");
        antL = body.getChild("antenna_left");
        antR = body.getChild("antenna_right");
        abdomen = body.getChild("abdomen");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial), f = 1 - rest;
        float fore = f * (-0.25f - 0.8f * Mth.sin(p)) + 0.25f * rest;
        float hind = f * (-0.2f - 0.7f * Mth.sin(p - 0.5f)) + 0.2f * rest;
        foreL.zRot += fore;
        foreR.zRot -= fore;
        hindL.zRot += hind;
        hindR.zRot -= hind;
        foreL.yRot -= 1.0f * rest;
        foreR.yRot += 1.0f * rest;
        hindL.yRot -= 0.8f * rest;
        hindR.yRot += 0.8f * rest;
        antL.yRot += 0.1f * Mth.sin(age * 0.15f);
        antR.yRot -= 0.1f * Mth.sin(age * 0.15f);
        abdomen.xRot += 0.08f * Mth.sin(age * 0.1f);
    }
}
```

### starhaven:reefdart

Reefdart — animator `Reefdart` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`) — reuses the Frostglint animator. Reefdart: the Frostglint's quick tail beat on a tall, flat body.

Inputs: idleBeat 0.25, beat 0.95 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.35 rad/tick = 18.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=5 (torso, head, snout, dorsal, anal_fin)
  fin_left  pivot=[1, 1, -1.5] abs=[1, -4, -1.5] rest-rot(deg)=[0, -30, 20]  boxes=1 (pectoral)
  fin_right  pivot=[-1, 1, -1.5] abs=[-1, -4, -1.5] rest-rot(deg)=[0, 30, -20]  boxes=1 (pectoral_2)
  tail  pivot=[0, 0, 3] abs=[0, -5, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -5, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -5, 0] | yRot | locomotion |
| `fin_left` | [1, -4, -1.5] | zRot | idle |
| `fin_right` | [-1, -4, -1.5] | zRot | idle |
| `tail` | [0, -5, 3] | yRot | locomotion, turn |
| `tail_fin` | [0, -5, 5] | yRot | locomotion, turn |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_right`, `tail`, `tail_fin` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail`, `tail_fin` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Frostglint implements CreatureModel.Animator {
    private final ModelPart body, tail, tailFin, finL, finR;

    public Frostglint(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        tailFin = tail.getChild("tail_fin");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        body.yRot += -0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f) + b * 0.35f;
        tailFin.yRot += 0.6f * a * Mth.sin(p - 1.8f) + b * 0.2f;
        finL.zRot += 0.3f * Mth.sin(age * 0.35f);
        finR.zRot -= 0.3f * Mth.sin(age * 0.35f);
    }
}
```

### starhaven:lantern_slug

Lantern Slug — animator `LanternSlug` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Lantern Slug: a slow side-to-side body wave, swaying cerata, twitching rhinophores; grazing lowers the head.

Inputs: idleBeat 0.05, beat 0.3 rad/tick; turn rate 4 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105, 0.1 rad/tick = 63, 0.13 rad/tick = 48.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
front  pivot=[0, -2, 0] abs=[0, -2, 0]  boxes=3 (foot_front, mantle_front, head)
  rhino_left  pivot=[1, -2, -5] abs=[1, -4, -5] rest-rot(deg)=[15, 0, 12]  boxes=1 (rhinophore)
  oral_left  pivot=[1.5, 0.3, -8] abs=[1.5, -1.7, -8] rest-rot(deg)=[0, -30, 0]  boxes=1 (oral)
  rhino_right  pivot=[-1, -2, -5] abs=[-1, -4, -5] rest-rot(deg)=[15, 0, -12]  boxes=1 (rhinophore_2)
  oral_right  pivot=[-1.5, 0.3, -8] abs=[-1.5, -1.7, -8] rest-rot(deg)=[0, 30, 0]  boxes=1 (oral_2)
  rear  pivot=[0, 0, 0] abs=[0, -2, 0]  boxes=2 (foot_rear, mantle_rear)
    tail  pivot=[0, 1, 6] abs=[0, -1, 6]  boxes=1 (tail_foot)
    cerata_4  pivot=[1.8, -2, 1.5] abs=[1.8, -4, 1.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_4)
    cerata_5  pivot=[-1.8, -2, 1.5] abs=[-1.8, -4, 1.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_5)
    cerata_6  pivot=[1.8, -2, 3.5] abs=[1.8, -4, 3.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_6)
    cerata_7  pivot=[-1.8, -2, 3.5] abs=[-1.8, -4, 3.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_7)
  cerata_0  pivot=[1.8, -2, -3.5] abs=[1.8, -4, -3.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_0)
  cerata_1  pivot=[-1.8, -2, -3.5] abs=[-1.8, -4, -3.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_1)
  cerata_2  pivot=[1.8, -2, -1.5] abs=[1.8, -4, -1.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_2)
  cerata_3  pivot=[-1.8, -2, -1.5] abs=[-1.8, -4, -1.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_3)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -2, 0] | xRot | display |
| `rhino_left` | [1, -4, -5] | xRot | idle |
| `oral_left` | [1.5, -1.7, -8] | yRot | idle |
| `rhino_right` | [-1, -4, -5] | xRot | idle |
| `oral_right` | [-1.5, -1.7, -8] | yRot | idle |
| `rear` | [0, -2, 0] | yRot | locomotion, turn |
| `tail` | [0, -1, 6] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `oral_left`, `oral_right`, `rear`, `rhino_left`, `rhino_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `rear`, `tail` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 18 ticks at amount 1 (2*pi/(0.05+0.30)) |
| `walk_fast` | `rear`, `tail` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 15 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `rear` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class LanternSlug implements CreatureModel.Animator {
    private final ModelPart rear, tail, head, rhL, rhR, oralL, oralR;
    private final ModelPart[] cerata = new ModelPart[8];

    public LanternSlug(ModelPart root) {
        ModelPart front = root.getChild("front");
        rear = front.getChild("rear");
        tail = rear.getChild("tail");
        head = front.getChild("head");
        rhL = front.getChild("rhino_left");
        rhR = front.getChild("rhino_right");
        oralL = front.getChild("oral_left");
        oralR = front.getChild("oral_right");
        for (int k = 0; k < 8; k++) cerata[k] = (k < 4 ? front : rear).getChild("cerata_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.3f + Math.min(1, amount(e, partial)), b = bend(e, partial);
        rear.yRot += 0.15f * a * Mth.sin(p) + b * 0.2f;
        tail.yRot += 0.25f * a * Mth.sin(p - 0.8f);
        head.xRot += 0.3f * display(e, partial);
        rhL.xRot += 0.1f * Mth.sin(age * 0.13f);
        rhR.xRot += 0.1f * Mth.sin(age * 0.13f + 0.9f);
        oralL.yRot += 0.2f * Mth.sin(age * 0.1f);
        oralR.yRot -= 0.2f * Mth.sin(age * 0.1f + 0.5f);
        for (int k = 0; k < 8; k++) cerata[k].zRot += 0.15f * Mth.sin(age * 0.06f + k);
    }
}
```

### starhaven:deepwing

Deepwing — animator `Deepwing` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Deepwing: slow wingbeats with the tips following, a gentle body rock, the whip tail trailing.

Inputs: idleBeat 0.05, beat 0.12 rad/tick; turn rate 2.5 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -6, 0] abs=[0, -6, 0]  boxes=4 (disc, spine, belly, head)
  horn_left  pivot=[5, 0, -14] abs=[5, -6, -14] rest-rot(deg)=[0, -12, 0]  boxes=1 (horn)
  wing_left  pivot=[7, 0, 0] abs=[7, -6, 0]  boxes=2 (wing_root, wing)
    wing_left_tip  pivot=[19, 0, 0] abs=[26, -6, 0]  boxes=1 (wing_tip)
  horn_right  pivot=[-5, 0, -14] abs=[-5, -6, -14] rest-rot(deg)=[0, 12, 0]  boxes=1 (horn_2)
  wing_right  pivot=[-7, 0, 0] abs=[-7, -6, 0]  boxes=2 (wing_root_2, wing_2)
    wing_right_tip  pivot=[-19, 0, 0] abs=[-26, -6, 0]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 12] abs=[0, -6, 12]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 12] abs=[0, -6, 24]  boxes=1 (whip)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -6, 0] | xRot | locomotion |
| `horn_left` | [5, -6, -14] | yRot | idle |
| `wing_left` | [7, -6, 0] | zRot | locomotion |
| `wing_left_tip` | [26, -6, 0] | zRot | locomotion |
| `horn_right` | [-5, -6, -14] | yRot | idle |
| `wing_right` | [-7, -6, 0] | zRot | locomotion |
| `wing_right_tip` | [-26, -6, 0] | zRot | locomotion |
| `tail_1` | [0, -6, 12] | yRot | locomotion, turn |
| `tail_2` | [0, -6, 24] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `horn_left`, `horn_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `swim` | `body`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `swim_fast` | `body`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail_1` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Deepwing implements CreatureModel.Animator {
    private final ModelPart body, wingL, wingR, tipL, tipR, t1, t2, hornL, hornR;

    public Deepwing(ModelPart root) {
        body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        t1 = body.getChild("tail_1");
        t2 = t1.getChild("tail_2");
        hornL = body.getChild("horn_left");
        hornR = body.getChild("horn_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.18f + 0.12f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        float w = a * Mth.sin(p), tip = 1.4f * a * Mth.sin(p - 0.7f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        body.xRot += 0.03f * Mth.sin(p);
        t1.yRot += 0.15f * Mth.sin(p * 0.5f - 1.0f) + b * 0.2f;
        t2.yRot += 0.3f * Mth.sin(p * 0.5f - 1.8f);
        hornL.yRot += 0.1f * Mth.sin(age * 0.05f);
        hornR.yRot -= 0.1f * Mth.sin(age * 0.05f);
    }
}
```

### starhaven:seep_crab

Seep Crab — animator `SeepCrab` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Seep Crab: a scuttling leg wave (lift on the swing), twitching eyes; feeding, its claws pick at the seep.

Inputs: idleBeat 0.06, beat 1 rad/tick; turn rate 14 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.12 rad/tick = 52, 0.3 rad/tick = 21, 0.4 rad/tick = 16.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (carapace, dome, under)
  eye_left  pivot=[1.5, -1, -2.5] abs=[1.5, -4, -2.5]  boxes=2 (stalk, eye)
  eye_right  pivot=[-1.5, -1, -2.5] abs=[-1.5, -4, -2.5]  boxes=2 (stalk_2, eye_2)
  claw_left  pivot=[3.5, 0.2, -3] abs=[3.5, -2.8, -3] rest-rot(deg)=[0, 30, 0]  boxes=1 (arm)
    pincer_left  pivot=[0, 0, -3] abs=[3.5, -2.8, -6]  boxes=1 (palm)
  claw_right  pivot=[-3.5, -0.2, -3] abs=[-3.5, -3.2, -3] rest-rot(deg)=[0, -30, 0]  boxes=1 (arm_2)
    pincer_right  pivot=[0, 0, -3] abs=[-3.5, -3.2, -6]  boxes=1 (palm_2)
  leg_l0  pivot=[4, 0, -1.5] abs=[4, -3, -1.5] rest-rot(deg)=[0, -21, 28]  boxes=1 (leg_upper)
    foot_l0  pivot=[3, 0, 0] abs=[7, -3, -1.5] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower)
  leg_r0  pivot=[-4, 0, -1.5] abs=[-4, -3, -1.5] rest-rot(deg)=[0, 21, -28]  boxes=1 (leg_upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-7, -3, -1.5] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_2)
  leg_l1  pivot=[4, 0, 0] abs=[4, -3, 0] rest-rot(deg)=[0, 0, 28]  boxes=1 (leg_upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[7, -3, 0] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_3)
  leg_r1  pivot=[-4, 0, 0] abs=[-4, -3, 0] rest-rot(deg)=[0, 0, -28]  boxes=1 (leg_upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-7, -3, 0] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_4)
  leg_l2  pivot=[4, 0, 1.5] abs=[4, -3, 1.5] rest-rot(deg)=[0, 21, 28]  boxes=1 (leg_upper_5)
    foot_l2  pivot=[3, 0, 0] abs=[7, -3, 1.5] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_5)
  leg_r2  pivot=[-4, 0, 1.5] abs=[-4, -3, 1.5] rest-rot(deg)=[0, -21, -28]  boxes=1 (leg_upper_6)
    foot_r2  pivot=[-3, 0, 0] abs=[-7, -3, 1.5] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_6)
  leg_l3  pivot=[4, 0, 3] abs=[4, -3, 3] rest-rot(deg)=[0, 42, 28]  boxes=1 (leg_upper_7)
    foot_l3  pivot=[3, 0, 0] abs=[7, -3, 3] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_7)
  leg_r3  pivot=[-4, 0, 3] abs=[-4, -3, 3] rest-rot(deg)=[0, -42, -28]  boxes=1 (leg_upper_8)
    foot_r3  pivot=[-3, 0, 0] abs=[-7, -3, 3] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_8)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `eye_left` | [1.5, -4, -2.5] | xRot | idle |
| `eye_right` | [-1.5, -4, -2.5] | xRot | idle |
| `claw_left` | [3.5, -2.8, -3] | xRot | display, idle |
| `pincer_left` | [3.5, -2.8, -6] | xRot | idle |
| `claw_right` | [-3.5, -3.2, -3] | xRot | display, idle |
| `leg_l0` | [4, -3, -1.5] | yRot, zRot | locomotion |
| `leg_r0` | [-4, -3, -1.5] | yRot, zRot | locomotion |
| `leg_l1` | [4, -3, 0] | yRot, zRot | locomotion |
| `leg_r1` | [-4, -3, 0] | yRot, zRot | locomotion |
| `leg_l2` | [4, -3, 1.5] | yRot, zRot | locomotion |
| `leg_r2` | [-4, -3, 1.5] | yRot, zRot | locomotion |
| `leg_l3` | [4, -3, 3] | yRot, zRot | locomotion |
| `leg_r3` | [-4, -3, 3] | yRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `claw_left`, `claw_right`, `eye_left`, `eye_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `pincer_left` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `claw_left`, `claw_right` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `claw_left`, `claw_right` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SeepCrab implements CreatureModel.Animator {
    private final ModelPart clawL, clawR, pincerL, eyeL, eyeR;
    private final ModelPart[] legL = new ModelPart[4], legR = new ModelPart[4];

    public SeepCrab(ModelPart root) {
        ModelPart body = root.getChild("body");
        clawL = body.getChild("claw_left");
        clawR = body.getChild("claw_right");
        pincerL = clawL.getChild("pincer_left");
        eyeL = body.getChild("eye_left");
        eyeR = body.getChild("eye_right");
        for (int i = 0; i < 4; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), pick = display(e, partial);
        clawL.xRot += -0.5f * pick * (0.6f + 0.4f * Mth.sin(age * 0.4f)) + 0.08f * Mth.sin(age * 0.1f);
        clawR.xRot += -0.5f * pick * (0.6f + 0.4f * Mth.sin(age * 0.4f + 2.0f)) + 0.08f * Mth.sin(age * 0.1f + 1);
        pincerL.xRot += 0.15f * Math.max(0, Mth.sin(age * 0.3f));
        eyeL.xRot += 0.1f * Mth.sin(age * 0.12f);
        eyeR.xRot += 0.1f * Mth.sin(age * 0.12f + 0.7f);
        for (int i = 0; i < 4; i++) {
            float qL = p + i * Mth.HALF_PI, qR = qL + Mth.PI;
            legL[i].yRot += 0.35f * a * Mth.sin(qL);
            legL[i].zRot += 0.25f * a * Math.max(0, Mth.cos(qL));
            legR[i].yRot += 0.35f * a * Mth.sin(qR);
            legR[i].zRot -= 0.25f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

### starhaven:cloudbell

Cloudbell — animator `Cloudbell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Cloudbell: the float pulses (rudder fins flare, the bladder squeezes), tendrils and ribbons trail.

Inputs: idleBeat 0.05, beat 0.12 rad/tick; turn rate 3 deg/tick; display = unused; rest = unused.
Age-driven sways (period in ticks): 0.04 rad/tick = 157, 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -22, 0] abs=[0, -22, 0]  boxes=7 (bladder, dome, cap, crest, belt, heart, mouth)
  fin_front  pivot=[0, 5, -8] abs=[0, -17, -8]  boxes=1 (fin)
  fin_back  pivot=[0, 5, 8] abs=[0, -17, 8]  boxes=1 (fin_2)
  fin_left  pivot=[8, 5, 0] abs=[8, -17, 0]  boxes=1 (fin_3)
  fin_right  pivot=[-8, 5, 0] abs=[-8, -17, 0]  boxes=1 (fin_4)
  tendril_0  pivot=[5, 7, 0] abs=[5, -15, 0]  boxes=1 (strand)
    tendril_0_2  pivot=[0, 6, 0] abs=[5, -9, 0]  boxes=1 (strand_2)
  tendril_1  pivot=[-5, 7, 0] abs=[-5, -15, 0]  boxes=1 (strand_3)
    tendril_1_2  pivot=[0, 6, 0] abs=[-5, -9, 0]  boxes=1 (strand_4)
  tendril_2  pivot=[2.5, 7, 4.5] abs=[2.5, -15, 4.5]  boxes=1 (strand_5)
    tendril_2_2  pivot=[0, 6, 0] abs=[2.5, -9, 4.5]  boxes=1 (strand_6)
  tendril_3  pivot=[-2.5, 7, 4.5] abs=[-2.5, -15, 4.5]  boxes=1 (strand_7)
    tendril_3_2  pivot=[0, 6, 0] abs=[-2.5, -9, 4.5]  boxes=1 (strand_8)
  tendril_4  pivot=[2.5, 7, -4.5] abs=[2.5, -15, -4.5]  boxes=1 (strand_9)
    tendril_4_2  pivot=[0, 6, 0] abs=[2.5, -9, -4.5]  boxes=1 (strand_10)
  tendril_5  pivot=[-2.5, 7, -4.5] abs=[-2.5, -15, -4.5]  boxes=1 (strand_11)
    tendril_5_2  pivot=[0, 6, 0] abs=[-2.5, -9, -4.5]  boxes=1 (strand_12)
  ribbon_left  pivot=[1.5, 8, 0] abs=[1.5, -14, 0]  boxes=1 (ribbon)
  ribbon_right  pivot=[-1.5, 8, 0] abs=[-1.5, -14, 0]  boxes=1 (ribbon_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -22, 0] | xScale, yScale | locomotion |
| `fin_front` | [0, -17, -8] | xRot | locomotion |
| `fin_back` | [0, -17, 8] | xRot | locomotion |
| `fin_left` | [8, -17, 0] | zRot | locomotion |
| `fin_right` | [-8, -17, 0] | zRot | locomotion |
| `tendril_0` | [5, -15, 0] | xRot, zRot | idle, locomotion |
| `tendril_0_2` | [5, -9, 0] | xRot, zRot | idle, locomotion |
| `tendril_1` | [-5, -15, 0] | xRot, zRot | idle, locomotion |
| `tendril_1_2` | [-5, -9, 0] | xRot, zRot | idle, locomotion |
| `tendril_2` | [2.5, -15, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_2_2` | [2.5, -9, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_3` | [-2.5, -15, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_3_2` | [-2.5, -9, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_4` | [2.5, -15, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_4_2` | [2.5, -9, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_5` | [-2.5, -15, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_5_2` | [-2.5, -9, -4.5] | xRot, zRot | idle, locomotion |
| `ribbon_left` | [1.5, -14, 0] | xRot, zRot | idle |
| `ribbon_right` | [-1.5, -14, 0] | xRot, zRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `ribbon_left`, `ribbon_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `fly` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `fly_fast` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Cloudbell implements CreatureModel.Animator {
    private final ModelPart body, front, back, left, right, ribL, ribR;
    private final ModelPart[][] tendrils = new ModelPart[6][2];

    public Cloudbell(ModelPart root) {
        body = root.getChild("body");
        front = body.getChild("fin_front");
        back = body.getChild("fin_back");
        left = body.getChild("fin_left");
        right = body.getChild("fin_right");
        ribL = body.getChild("ribbon_left");
        ribR = body.getChild("ribbon_right");
        for (int k = 0; k < 6; k++) {
            tendrils[k][0] = body.getChild("tendril_" + k);
            tendrils[k][1] = tendrils[k][0].getChild("tendril_" + k + "_2");
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        float flare = 0.2f + 0.35f * pulse;
        front.xRot += flare;
        back.xRot -= flare;
        left.zRot += flare;
        right.zRot -= flare;
        body.xScale = body.zScale = 1 - 0.04f * pulse;
        body.yScale = 1 + 0.03f * pulse;
        ribL.xRot += 0.1f * Mth.sin(age * 0.05f);
        ribL.zRot += 0.05f * Mth.sin(age * 0.04f);
        ribR.xRot += 0.1f * Mth.sin(age * 0.05f + 1.3f);
        ribR.zRot -= 0.05f * Mth.sin(age * 0.04f + 0.5f);
        for (int k = 0; k < 6; k++) {
            float sway = 0.12f * Mth.sin(age * 0.05f + k * 1.1f);
            tendrils[k][0].xRot += sway - 0.08f * pulse;
            tendrils[k][0].zRot += 0.1f * Mth.cos(age * 0.04f + k);
            tendrils[k][1].xRot += sway * 1.5f;
        }
    }
}
```

### starhaven:shardwing

Shardwing — animator `Shardwing` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Shardwing: rapid figure-eight wingbeats, hindwings lagging, the tail vanes steering.

Inputs: idleBeat 0.9, beat 1.4 rad/tick; turn rate 12 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=6 (torso, head, beak, spine, spine_2, spine_3)
  forewing_left  pivot=[1.5, -0.5, -1.5] abs=[1.5, -4.5, -1.5]  boxes=1 (forewing)
  hindwing_left  pivot=[1.5, -0.3, 1] abs=[1.5, -4.3, 1]  boxes=1 (hindwing)
  forewing_right  pivot=[-1.5, -0.5, -1.5] abs=[-1.5, -4.5, -1.5]  boxes=1 (forewing_2)
  hindwing_right  pivot=[-1.5, -0.3, 1] abs=[-1.5, -4.3, 1]  boxes=1 (hindwing_2)
  tail  pivot=[0, 0, 3] abs=[0, -4, 3]  boxes=1 (tail_body)
    tail_vanes  pivot=[0, 0, 4] abs=[0, -4, 7]  boxes=2 (vane_v, vane_h)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `forewing_left` | [1.5, -4.5, -1.5] | yRot, zRot | locomotion |
| `hindwing_left` | [1.5, -4.3, 1] | zRot | locomotion |
| `forewing_right` | [-1.5, -4.5, -1.5] | yRot, zRot | locomotion |
| `hindwing_right` | [-1.5, -4.3, 1] | zRot | locomotion |
| `tail` | [0, -4, 3] | yRot | idle, turn |
| `tail_vanes` | [0, -4, 7] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right`, `tail`, `tail_vanes` | always (no movement); swimPhase advances at idleBeat 0.90 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 7 ticks) |
| `fly` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.90+1.40)) |
| `fly_fast` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 2 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Shardwing implements CreatureModel.Animator {
    private final ModelPart foreL, foreR, hindL, hindR, tail, vanes;

    public Shardwing(ModelPart root) {
        ModelPart body = root.getChild("body");
        foreL = body.getChild("forewing_left");
        foreR = body.getChild("forewing_right");
        hindL = body.getChild("hindwing_left");
        hindR = body.getChild("hindwing_right");
        tail = body.getChild("tail");
        vanes = tail.getChild("tail_vanes");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), b = bend(e, partial);
        float fore = -0.15f - 0.9f * Mth.sin(p), hind = -0.1f - 0.75f * Mth.sin(p - 0.8f), sweep = 0.25f * Mth.cos(p);
        foreL.zRot += fore;
        foreR.zRot -= fore;
        foreL.yRot += sweep;
        foreR.yRot -= sweep;
        hindL.zRot += hind;
        hindR.zRot -= hind;
        tail.yRot += 0.15f * Mth.sin(age * 0.1f) + b * 0.3f;
        vanes.yRot += 0.2f * Mth.sin(age * 0.1f - 0.6f);
    }
}
```

### starhaven:cinder_skink

Cinder Skink — animator `CinderSkink` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Cinder Skink: a lizard's S-bend walk with diagonal leg pairs; basking, it lifts its head.

Inputs: idleBeat 0.05, beat 0.9 rad/tick; turn rate 15 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=4 (torso, spike, spike_2, spike_3)
  head  pivot=[0, 0, -4] abs=[0, -3, -4]  boxes=2 (skull, snout)
  leg_l0  pivot=[2.5, 0.5, -3] abs=[2.5, -2.5, -3] rest-rot(deg)=[0, -25, 0]  boxes=1 (upper)
    foot_l0  pivot=[3, 0, 0] abs=[5.5, -2.5, -3]  boxes=1 (foot)
  leg_r0  pivot=[-2.5, 0.5, -3] abs=[-2.5, -2.5, -3] rest-rot(deg)=[0, 25, 0]  boxes=1 (upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-5.5, -2.5, -3]  boxes=1 (foot_2)
  leg_l1  pivot=[2.5, 0.5, 3] abs=[2.5, -2.5, 3] rest-rot(deg)=[0, 25, 0]  boxes=1 (upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[5.5, -2.5, 3]  boxes=1 (foot_3)
  leg_r1  pivot=[-2.5, 0.5, 3] abs=[-2.5, -2.5, 3] rest-rot(deg)=[0, -25, 0]  boxes=1 (upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-5.5, -2.5, 3]  boxes=1 (foot_4)
  tail_1  pivot=[0, 0, 4] abs=[0, -3, 4]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 5] abs=[0, -3, 9]  boxes=1 (tail_b)
      tail_3  pivot=[0, 0, 5] abs=[0, -3, 14]  boxes=1 (tail_c)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `head` | [0, -3, -4] | xRot, yRot | display, idle, locomotion |
| `leg_l0` | [2.5, -2.5, -3] | yRot | locomotion |
| `foot_l0` | [5.5, -2.5, -3] | zRot | locomotion |
| `leg_r0` | [-2.5, -2.5, -3] | yRot | locomotion |
| `foot_r0` | [-5.5, -2.5, -3] | zRot | locomotion |
| `leg_l1` | [2.5, -2.5, 3] | yRot | locomotion |
| `foot_l1` | [5.5, -2.5, 3] | zRot | locomotion |
| `leg_r1` | [-2.5, -2.5, 3] | yRot | locomotion |
| `foot_r1` | [-5.5, -2.5, 3] | zRot | locomotion |
| `tail_1` | [0, -3, 4] | yRot | idle, locomotion |
| `tail_2` | [0, -3, 9] | yRot | idle, locomotion |
| `tail_3` | [0, -3, 14] | yRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class CinderSkink implements CreatureModel.Animator {
    private final ModelPart body, head, t1, t2, t3;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], footL = new ModelPart[2], footR = new ModelPart[2];

    public CinderSkink(ModelPart root) {
        body = root.getChild("body");
        head = body.getChild("head");
        t1 = body.getChild("tail_1");
        t2 = t1.getChild("tail_2");
        t3 = t2.getChild("tail_3");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            footL[i] = legL[i].getChild("foot_l" + i);
            footR[i] = legR[i].getChild("foot_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), bask = display(e, partial);
        body.yRot += 0.12f * a * Mth.sin(p);
        head.xRot -= 0.25f * bask;
        head.yRot += -0.15f * a * Mth.sin(p) + 0.08f * Mth.sin(age * 0.05f);
        t1.yRot += -0.2f * a * Mth.sin(p - 0.5f) + 0.1f * Mth.sin(age * 0.06f);
        t2.yRot += -0.3f * a * Mth.sin(p - 1.0f) + 0.15f * Mth.sin(age * 0.06f - 0.5f);
        t3.yRot += -0.3f * a * Mth.sin(p - 1.5f) + 0.2f * Mth.sin(age * 0.06f - 1.0f);
        for (int i = 0; i < 2; i++) {
            float qL = p + (i % 2 == 0 ? 0 : Mth.PI), qR = p + (i % 2 == 0 ? Mth.PI : 0);     // diagonal pairs
            legL[i].yRot += 0.6f * a * Mth.sin(qL);
            legR[i].yRot += 0.6f * a * Mth.sin(qR);
            footL[i].zRot -= 0.3f * a * Math.max(0, Mth.cos(qL));
            footR[i].zRot += 0.3f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

### starhaven:ash_delver

Ash Delver — animator `AshDelver` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ash Delver: spade forelimbs paddle as it moves, the head lifts to sniff, the feelers twitch.

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 8 deg/tick; display = unused; rest = burrow.
Age-driven sways (period in ticks): 0.07 rad/tick = 90, 0.08 rad/tick = 79, 0.3 rad/tick = 21, 0.5 rad/tick = 13.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=5 (trunk, plate, plate_2, plate_3, rump)
  head  pivot=[0, 1, -5] abs=[0, -4, -5]  boxes=2 (shovel, snout)
    feelers  pivot=[0, 1, -9] abs=[0, -3, -14]  boxes=6 (feeler, feeler_2, feeler_3, feeler_4, feeler_5, feeler_6)
  arm_left  pivot=[5, 2, -3] abs=[5, -3, -3] rest-rot(deg)=[0, 0, 20]  boxes=1 (spade)
  hind_left  pivot=[4.5, 2.5, 5] abs=[4.5, -2.5, 5]  boxes=1 (hind_leg)
  arm_right  pivot=[-5, 2, -3] abs=[-5, -3, -3] rest-rot(deg)=[0, 0, -20]  boxes=1 (spade_2)
  hind_right  pivot=[-4.5, 2.5, 5] abs=[-4.5, -2.5, 5]  boxes=1 (hind_leg_2)
  tail  pivot=[0, 1, 9] abs=[0, -4, 9]  boxes=1 (tail_skin)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -4, -5] | xRot | idle, rest |
| `feelers` | [0, -3, -14] | zRot | idle |
| `arm_left` | [5, -3, -3] | xRot | idle, locomotion, rest |
| `hind_left` | [4.5, -2.5, 5] | xRot | locomotion |
| `arm_right` | [-5, -3, -3] | xRot | idle, locomotion, rest |
| `hind_right` | [-4.5, -2.5, 5] | xRot | locomotion |
| `tail` | [0, -4, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_left`, `arm_right`, `feelers`, `head`, `hind_left`, `hind_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `arm_left`, `arm_right`, `hind_left`, `hind_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `arm_left`, `arm_right`, `hind_left`, `hind_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `burrow` | `arm_left`, `arm_right`, `head` | synced REST (2 = buried); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class AshDelver implements CreatureModel.Animator {
    private final ModelPart head, feelers, armL, armR, hindL, hindR, tail;

    public AshDelver(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        feelers = head.getChild("feelers");
        armL = body.getChild("arm_left");
        armR = body.getChild("arm_right");
        hindL = body.getChild("hind_left");
        hindR = body.getChild("hind_right");
        tail = body.getChild("tail");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), rest = rest(e, partial);
        float dig = Math.max(a, rest * 0.6f);                       // it digs itself in, paddling
        armL.xRot += 0.6f * dig * Mth.sin(p + rest * age * 0.3f);
        armR.xRot -= 0.6f * dig * Mth.sin(p + rest * age * 0.3f);
        hindL.xRot -= 0.4f * a * Mth.sin(p);
        hindR.xRot += 0.4f * a * Mth.sin(p);
        head.xRot -= (1 - rest) * 0.12f * Math.max(0, Mth.sin(age * 0.07f));
        feelers.zRot += 0.3f * Mth.sin(age * 0.5f);
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
    }
}
```

## Elysian system (Zephyria, Aurora, Pelagia) — 10 species

### starhaven:windray

Windray — animator `Windray` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Windray: slow, deep wingbeats rippling out to the tips; the whip tail and head lobes trail.

Inputs: idleBeat 0.06, beat 0.18 rad/tick; turn rate 3 deg/tick; display = unused; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -6, 0] abs=[0, -6, 0]  boxes=2 (torso, head)
  lobe_left  pivot=[3, 0.5, -11] abs=[3, -5.5, -11] rest-rot(deg)=[-15, 0, 0]  boxes=1 (lobe)
  wing_left  pivot=[5, 0, -2] abs=[5, -6, -2]  boxes=1 (wing)
    wing_left_tip  pivot=[10, 0, 0] abs=[15, -6, -2]  boxes=1 (wing_tip)
  lobe_right  pivot=[-3, 0.5, -11] abs=[-3, -5.5, -11] rest-rot(deg)=[-15, 0, 0]  boxes=1 (lobe_2)
  wing_right  pivot=[-5, 0, -2] abs=[-5, -6, -2]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-10, 0, 0] abs=[-15, -6, -2]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 7] abs=[0, -6, 7]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 8] abs=[0, -6, 15]  boxes=1 (tail_end)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `lobe_left` | [3, -5.5, -11] | xRot | idle |
| `wing_left` | [5, -6, -2] | zRot | locomotion |
| `wing_left_tip` | [15, -6, -2] | zRot | locomotion |
| `lobe_right` | [-3, -5.5, -11] | xRot | idle |
| `wing_right` | [-5, -6, -2] | zRot | locomotion |
| `wing_right_tip` | [-15, -6, -2] | zRot | locomotion |
| `tail_1` | [0, -6, 7] | yRot | locomotion |
| `tail_2` | [0, -6, 15] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `lobe_left`, `lobe_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `fly` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Windray implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2, lobeL, lobeR;

    public Windray(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        lobeL = body.getChild("lobe_left");
        lobeR = body.getChild("lobe_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.1f * Math.min(1, amount(e, partial));
        float w = a * Mth.sin(p), tip = 1.3f * a * Mth.sin(p - 0.8f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.2f * Mth.sin(p * 0.5f - 1.0f);
        tail2.yRot += 0.35f * Mth.sin(p * 0.5f - 1.9f);
        lobeL.xRot += 0.15f * Mth.sin(age * 0.06f);
        lobeR.xRot += 0.15f * Mth.sin(age * 0.06f + 1);
    }
}
```

### starhaven:puffkin

Puffkin — animator `Puffkin` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Puffkin: the sac swells and eases with each pulse; feelers fan to steer, the crest flicks.

Inputs: idleBeat 0.15, beat 0.6 rad/tick; turn rate 6 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=2 (sac, cap)
  crest  pivot=[0, -4.5, 0] abs=[0, -9.5, 0]  boxes=1 (crest_fin)
  feeler_0  pivot=[-1.5, 2.5, -1.5] abs=[-1.5, -2.5, -1.5]  boxes=1 (strand)
  feeler_1  pivot=[1.5, 2.5, -1.5] abs=[1.5, -2.5, -1.5]  boxes=1 (strand_2)
  feeler_2  pivot=[-1.5, 2.5, 1.5] abs=[-1.5, -2.5, 1.5]  boxes=1 (strand_3)
  feeler_3  pivot=[1.5, 2.5, 1.5] abs=[1.5, -2.5, 1.5]  boxes=1 (strand_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -5, 0] | xScale, yScale | locomotion |
| `crest` | [0, -9.5, 0] | yRot | idle |
| `feeler_0` | [-1.5, -2.5, -1.5] | xRot, zRot | locomotion |
| `feeler_1` | [1.5, -2.5, -1.5] | xRot, zRot | locomotion |
| `feeler_2` | [-1.5, -2.5, 1.5] | xRot, zRot | locomotion |
| `feeler_3` | [1.5, -2.5, 1.5] | xRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `crest`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | always (no movement); swimPhase advances at idleBeat 0.15 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 42 ticks) |
| `fly` | `body`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.15+0.60)) |
| `fly_fast` | `body`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Puffkin implements CreatureModel.Animator {
    private final ModelPart body, crest;
    private final ModelPart[] feelers = new ModelPart[4];

    public Puffkin(ModelPart root) {
        body = root.getChild("body");
        crest = body.getChild("crest");
        for (int k = 0; k < 4; k++) feelers[k] = body.getChild("feeler_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float pulse = Mth.sin(p);
        body.xScale = body.zScale = 1 + 0.06f * pulse;
        body.yScale = 1 - 0.04f * pulse;
        crest.yRot += 0.2f * Mth.sin(age * 0.1f);
        for (int k = 0; k < 4; k++) {
            feelers[k].xRot += 0.35f * Mth.sin(p + k * 1.3f);
            feelers[k].zRot += 0.2f * Mth.cos(p * 0.7f + k);
        }
    }
}
```

### starhaven:plumehorn

Plumehorn — animator `Plumehorn` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Plumehorn: a brisk diagonal gait; grazing drops the neck; ears flick, the tail plume twitches.

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 12 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.13 rad/tick = 48, 0.2 rad/tick = 31.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -12, 0] abs=[0, -12, 0]  boxes=2 (torso, saddle)
  neck  pivot=[0, -2, -6] abs=[0, -14, -6] rest-rot(deg)=[-30, 0, 0]  boxes=1 (neck_wool)
    head  pivot=[0, 0, -5] abs=[0, -14, -11] rest-rot(deg)=[40, 0, 0]  boxes=1 (skull)
      horn_left  pivot=[1.5, -2, -2] abs=[1.5, -16, -13] rest-rot(deg)=[35, 15, 0]  boxes=4 (horn, horn_2, horn_3, plume)
      ear_left  pivot=[2, -1, -1] abs=[2, -15, -12] rest-rot(deg)=[0, 0, 40]  boxes=1 (ear)
      horn_right  pivot=[-1.5, -2, -2] abs=[-1.5, -16, -13] rest-rot(deg)=[35, -15, 0]  boxes=4 (horn_4, horn_5, horn_6, plume_2)
      ear_right  pivot=[-2, -1, -1] abs=[-2, -15, -12] rest-rot(deg)=[0, 0, -40]  boxes=1 (ear_2)
  tail  pivot=[0, -3, 6] abs=[0, -15, 6] rest-rot(deg)=[30, 0, 0]  boxes=1 (tuft)
  leg_fl  pivot=[2, 0, -4] abs=[2, -12, -4]  boxes=1 (thigh)
  leg_fr  pivot=[-2, 0, -4] abs=[-2, -12, -4]  boxes=1 (thigh_2)
  leg_hl  pivot=[2, 0, 4] abs=[2, -12, 4]  boxes=1 (thigh_3)
  leg_hr  pivot=[-2, 0, 4] abs=[-2, -12, 4]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -14, -6] | xRot | display, idle |
| `head` | [0, -14, -11] | xRot | display |
| `ear_left` | [2, -15, -12] | zRot | idle |
| `ear_right` | [-2, -15, -12] | zRot | idle |
| `tail` | [0, -15, 6] | yRot | idle |
| `leg_fl` | [2, -12, -4] | xRot | locomotion |
| `leg_fr` | [-2, -12, -4] | xRot | locomotion |
| `leg_hl` | [2, -12, 4] | xRot | locomotion |
| `leg_hr` | [-2, -12, 4] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `ear_left`, `ear_right`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `tail` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Plumehorn implements CreatureModel.Animator {
    private final ModelPart neck, head, earL, earR, tail, fl, fr, hl, hr;

    public Plumehorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        earL = head.getChild("ear_left");
        earR = head.getChild("ear_right");
        tail = body.getChild("tail");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.8f * graze + 0.04f * Mth.sin(age * 0.05f);
        head.xRot += 0.3f * graze;
        tail.yRot += 0.3f * Mth.sin(age * 0.2f);
        earL.zRot += 0.15f * Mth.sin(age * 0.13f);
        earR.zRot -= 0.15f * Mth.sin(age * 0.13f + 0.7f);
        walk(fl, fr, hl, hr, p, 0.6f * a);
    }
}
```

### starhaven:shimmerhorn

Shimmerhorn — animator `Shimmerhorn` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Shimmerhorn: a long-legged stride (shins fold on the swing); grazing lowers the long neck; antlers sway.

Inputs: idleBeat 0.03, beat 0.5 rad/tick; turn rate 9 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.04 rad/tick = 157, 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -20, 0] abs=[0, -20, 0]  boxes=1 (torso)
  neck  pivot=[0, -2, -8] abs=[0, -22, -8] rest-rot(deg)=[-40, 0, 0]  boxes=1 (neck_hide)
    head  pivot=[0, 0, -9] abs=[0, -22, -17] rest-rot(deg)=[55, 0, 0]  boxes=2 (skull, muzzle)
      antler_left  pivot=[1.5, -2, -2] abs=[1.5, -24, -19] rest-rot(deg)=[20, 20, 25]  boxes=2 (beam, frond)
      antler_right  pivot=[-1.5, -2, -2] abs=[-1.5, -24, -19] rest-rot(deg)=[20, -20, -25]  boxes=2 (beam_2, frond_2)
  tail  pivot=[0, -3, 9] abs=[0, -23, 9] rest-rot(deg)=[-35, 0, 0]  boxes=1 (tail_hide)
  leg_fl  pivot=[2.4, 0, -6.5] abs=[2.4, -20, -6.5]  boxes=1 (thigh)
    shin_fl  pivot=[0, 9, 0] abs=[2.4, -11, -6.5]  boxes=1 (shin)
  leg_fr  pivot=[-2.4, 0, -6.5] abs=[-2.4, -20, -6.5]  boxes=1 (thigh_2)
    shin_fr  pivot=[0, 9, 0] abs=[-2.4, -11, -6.5]  boxes=1 (shin_2)
  leg_hl  pivot=[2.4, 0, 6.5] abs=[2.4, -20, 6.5]  boxes=1 (thigh_3)
    shin_hl  pivot=[0, 9, 0] abs=[2.4, -11, 6.5]  boxes=1 (shin_3)
  leg_hr  pivot=[-2.4, 0, 6.5] abs=[-2.4, -20, 6.5]  boxes=1 (thigh_4)
    shin_hr  pivot=[0, 9, 0] abs=[-2.4, -11, 6.5]  boxes=1 (shin_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -22, -8] | xRot | display, idle |
| `head` | [0, -22, -17] | xRot | display |
| `antler_left` | [1.5, -24, -19] | zRot | idle |
| `antler_right` | [-1.5, -24, -19] | zRot | idle |
| `tail` | [0, -23, 9] | yRot | idle |
| `leg_fl` | [2.4, -20, -6.5] | xRot | locomotion |
| `shin_fl` | [2.4, -11, -6.5] | xRot | locomotion |
| `leg_fr` | [-2.4, -20, -6.5] | xRot | locomotion |
| `shin_fr` | [-2.4, -11, -6.5] | xRot | locomotion |
| `leg_hl` | [2.4, -20, 6.5] | xRot | locomotion |
| `shin_hl` | [2.4, -11, 6.5] | xRot | locomotion |
| `leg_hr` | [-2.4, -20, 6.5] | xRot | locomotion |
| `shin_hr` | [-2.4, -11, 6.5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `antler_left`, `antler_right`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Shimmerhorn implements CreatureModel.Animator {
    private final ModelPart neck, head, antL, antR, tail;
    private final ModelPart[] legs = new ModelPart[4], shins = new ModelPart[4];
    private static final String[] TAGS = {"fl", "fr", "hl", "hr"};
    private static final float[] OFF = {0, Mth.PI, Mth.PI, 0};

    public Shimmerhorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        antL = head.getChild("antler_left");
        antR = head.getChild("antler_right");
        tail = body.getChild("tail");
        for (int i = 0; i < 4; i++) {
            legs[i] = body.getChild("leg_" + TAGS[i]);
            shins[i] = legs[i].getChild("shin_" + TAGS[i]);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.9f * graze + 0.04f * Mth.sin(age * 0.04f);
        head.xRot += 0.35f * graze;
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
        antL.zRot += 0.04f * Mth.sin(age * 0.03f);
        antR.zRot -= 0.04f * Mth.sin(age * 0.03f);
        for (int i = 0; i < 4; i++) {
            legs[i].xRot += 0.5f * a * Mth.sin(p + OFF[i]);
            shins[i].xRot += 0.4f * a * Math.max(0, -Mth.cos(p + OFF[i]));
        }
    }
}
```

### starhaven:glimmerkit

Glimmerkit — animator `Glimmerkit` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Glimmerkit: a quick scamper; the tail curls and wags, ears flick, the head tilts as it looks at you.

Inputs: idleBeat 0.06, beat 1 rad/tick; turn rate 16 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.07 rad/tick = 90, 0.12 rad/tick = 52, 0.15 rad/tick = 42, 0.17 rad/tick = 37, 0.21 rad/tick = 30.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=1 (torso)
  head  pivot=[0, -1.5, -3] abs=[0, -5.5, -3]  boxes=2 (skull, snout)
    ear_left  pivot=[1.8, -2.5, -2] abs=[1.8, -8, -5] rest-rot(deg)=[0, 0, 20]  boxes=1 (ear)
    ear_right  pivot=[-1.8, -2.5, -2] abs=[-1.8, -8, -5] rest-rot(deg)=[0, 0, -20]  boxes=1 (ear_2)
  tail  pivot=[0, -1, 3] abs=[0, -5, 3] rest-rot(deg)=[50, 0, 0]  boxes=1 (tail_fur)
    tail_tip  pivot=[0, 0, 4] abs=[0, -5, 7] rest-rot(deg)=[30, 0, 0]  boxes=1 (tail_glow)
  leg_fl  pivot=[1.2, 0, -2] abs=[1.2, -4, -2]  boxes=1 (thigh)
  leg_fr  pivot=[-1.2, 0, -2] abs=[-1.2, -4, -2]  boxes=1 (thigh_2)
  leg_hl  pivot=[1.2, 0, 2] abs=[1.2, -4, 2]  boxes=1 (thigh_3)
  leg_hr  pivot=[-1.2, 0, 2] abs=[-1.2, -4, 2]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -5.5, -3] | xRot, yRot | idle |
| `ear_left` | [1.8, -8, -5] | zRot | idle |
| `ear_right` | [-1.8, -8, -5] | zRot | idle |
| `tail` | [0, -5, 3] | xRot, yRot | idle |
| `tail_tip` | [0, -5, 7] | yRot | idle |
| `leg_fl` | [1.2, -4, -2] | xRot | locomotion |
| `leg_fr` | [-1.2, -4, -2] | xRot | locomotion |
| `leg_hl` | [1.2, -4, 2] | xRot | locomotion |
| `leg_hr` | [-1.2, -4, 2] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `ear_left`, `ear_right`, `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Glimmerkit implements CreatureModel.Animator {
    private final ModelPart head, earL, earR, tail, tailTip, fl, fr, hl, hr;

    public Glimmerkit(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        earL = head.getChild("ear_left");
        earR = head.getChild("ear_right");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial));
        tail.xRot += 0.1f * Mth.sin(age * 0.15f);
        tail.yRot += 0.35f * Mth.sin(age * 0.12f);
        tailTip.yRot += 0.3f * Mth.sin(age * 0.12f - 0.6f);
        head.xRot += 0.06f * Mth.sin(age * 0.07f);
        head.yRot += 0.15f * Mth.sin(age * 0.03f);
        earL.zRot += 0.2f * Math.max(0, Mth.sin(age * 0.21f));
        earR.zRot -= 0.2f * Math.max(0, Mth.sin(age * 0.17f + 1));
        walk(fl, fr, hl, hr, p, 0.8f * a);
    }
}
```

### starhaven:nightwisp

Nightwisp — animator `Nightwisp` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Nightwisp: the veils flex as it glides; roosting (hanging by day) it folds them around itself.

Inputs: idleBeat 0.12, beat 0.5 rad/tick; turn rate 10 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.07 rad/tick = 90, 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (torso, head)
  wing_left  pivot=[1, -0.5, -1] abs=[1, -3.5, -1]  boxes=1 (veil)
    wing_left_tip  pivot=[6, 0, 0] abs=[7, -3.5, -1]  boxes=1 (veil_tip)
  wing_right  pivot=[-1, -0.5, -1] abs=[-1, -3.5, -1]  boxes=1 (veil_2)
    wing_right_tip  pivot=[-6, 0, 0] abs=[-7, -3.5, -1]  boxes=1 (veil_tip_2)
  tail_1  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (ribbon)
    tail_2  pivot=[0, 0, 5] abs=[0, -3, 8]  boxes=1 (vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1, -3.5, -1] | zRot | locomotion, rest |
| `wing_left_tip` | [7, -3.5, -1] | zRot | locomotion, rest |
| `wing_right` | [-1, -3.5, -1] | zRot | locomotion, rest |
| `wing_right_tip` | [-7, -3.5, -1] | zRot | locomotion, rest |
| `tail_1` | [0, -3, 3] | xRot, yRot | idle |
| `tail_2` | [0, -3, 8] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Nightwisp implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public Nightwisp(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial);
        float flex = 0.15f * Mth.sin(p), tip = 0.25f * Mth.sin(p - 0.6f);
        wingL.zRot += flex - 1.3f * rest;
        wingR.zRot += -flex + 1.3f * rest;
        tipL.zRot += tip - 1.0f * rest;
        tipR.zRot += -tip + 1.0f * rest;
        tail1.xRot += 0.1f * Mth.sin(age * 0.09f);
        tail1.yRot += 0.2f * Mth.sin(age * 0.07f);
        tail2.yRot += 0.3f * Mth.sin(age * 0.07f - 0.8f);
    }
}
```

### starhaven:thornmaw

Thornmaw — animator `Thornmaw` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Thornmaw: a low prowl; warning, it raises its head, gapes and rattles its quills (the whole crest shivers).

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 10 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105, 0.5 rad/tick = 13, 0.8 rad/tick = 8, 2.2 rad/tick = 3.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -7, 0] abs=[0, -7, 0]  boxes=1 (torso)
  head  pivot=[0, 0, -8] abs=[0, -7, -8]  boxes=1 (skull)
    jaw  pivot=[0, 1, -1] abs=[0, -6, -9]  boxes=1 (jaw_bone)
  quills  pivot=[0, -3, 0] abs=[0, -10, 0]  boxes=10 (quill, quill_2, quill_3, quill_4, quill_5, quill_6, quill_7, quill_8, quill_9, quill_10)
  tail  pivot=[0, -1, 8] abs=[0, -8, 8] rest-rot(deg)=[-10, 0, 0]  boxes=1 (tail_hide)
    tail_tip  pivot=[0, 0, 6] abs=[0, -8, 14]  boxes=1 (tail_end)
  leg_fl  pivot=[3.5, 0, -5] abs=[3.5, -7, -5]  boxes=1 (thigh)
  leg_fr  pivot=[-3.5, 0, -5] abs=[-3.5, -7, -5]  boxes=1 (thigh_2)
  leg_hl  pivot=[3.5, 0, 5] abs=[3.5, -7, 5]  boxes=1 (thigh_3)
  leg_hr  pivot=[-3.5, 0, 5] abs=[-3.5, -7, 5]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -7, -8] | xRot, yRot | display, locomotion |
| `jaw` | [0, -6, -9] | xRot | display, idle |
| `quills` | [0, -10, 0] | yScale, zRot | display, idle |
| `tail` | [0, -8, 8] | yRot | display, idle |
| `tail_tip` | [0, -8, 14] | yRot | idle |
| `leg_fl` | [3.5, -7, -5] | xRot | locomotion |
| `leg_fr` | [-3.5, -7, -5] | xRot | locomotion |
| `leg_hl` | [3.5, -7, 5] | xRot | locomotion |
| `leg_hr` | [-3.5, -7, 5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `jaw`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `quills`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | `head`, `jaw`, `quills`, `tail` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `jaw`, `quills`, `tail` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Thornmaw implements CreatureModel.Animator {
    private final ModelPart head, jaw, quills, tail, tailTip, fl, fr, hl, hr;

    public Thornmaw(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        quills = body.getChild("quills");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        jaw.xRot += 0.6f * warn * (0.6f + 0.4f * Mth.sin(age * 0.5f));
        head.xRot -= 0.15f * warn;
        head.yRot += 0.1f * a * Mth.sin(p);
        quills.yScale = 1 + 0.35f * warn;
        quills.zRot += 0.04f * warn * Mth.sin(age * 2.2f);
        tail.yRot += 0.25f * Mth.sin(age * 0.06f) + 0.15f * warn * Mth.sin(age * 0.8f);
        tailTip.yRot += 0.3f * Mth.sin(age * 0.06f - 0.7f);
        walk(fl, fr, hl, hr, p, 0.55f * a);
    }
}
```

### starhaven:pearlback

Pearlback — animator `Pearlback` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Pearlback: long strokes of the front flippers (a turtle's flight), the rear ones steering; the head looks about.

Inputs: idleBeat 0.08, beat 0.3 rad/tick; turn rate 4 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=4 (plastron, shell, shell_top, shell_crown)
  head  pivot=[0, 1, -6.5] abs=[0, -3, -6.5]  boxes=1 (skull)
  flipper_fl  pivot=[5, 2, -4] abs=[5, -2, -4] rest-rot(deg)=[0, 20, 0]  boxes=1 (flipper)
  flipper_fr  pivot=[-5, 2, -4] abs=[-5, -2, -4] rest-rot(deg)=[0, -20, 0]  boxes=1 (flipper_2)
  flipper_hl  pivot=[5, 2, 4] abs=[5, -2, 4] rest-rot(deg)=[0, -25, 0]  boxes=1 (flipper_3)
  flipper_hr  pivot=[-5, 2, 4] abs=[-5, -2, 4] rest-rot(deg)=[0, 25, 0]  boxes=1 (flipper_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -3, -6.5] | xRot, yRot | idle |
| `flipper_fl` | [5, -2, -4] | yRot, zRot | locomotion |
| `flipper_fr` | [-5, -2, -4] | yRot, zRot | locomotion |
| `flipper_hl` | [5, -2, 4] | yRot | locomotion |
| `flipper_hr` | [-5, -2, 4] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr`, `head` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `swim` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `swim_fast` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Pearlback implements CreatureModel.Animator {
    private final ModelPart head, fl, fr, hl, hr;

    public Pearlback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        fl = body.getChild("flipper_fl");
        fr = body.getChild("flipper_fr");
        hl = body.getChild("flipper_hl");
        hr = body.getChild("flipper_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.4f + 0.4f * Math.min(1, amount(e, partial));
        float stroke = a * Mth.sin(p);
        head.xRot += 0.08f * Mth.sin(age * 0.05f);
        head.yRot += 0.12f * Mth.sin(age * 0.03f);
        fl.yRot += 0.3f * stroke;
        fl.zRot += 0.5f * stroke;
        fr.yRot -= 0.3f * stroke;
        fr.zRot -= 0.5f * stroke;
        hl.yRot += 0.25f * Mth.sin(p - 1.2f);
        hr.yRot -= 0.25f * Mth.sin(p - 1.2f);
    }
}
```

### starhaven:sunskipper

Sunskipper — animator `Sunskipper` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Sunskipper: a quick tail beat; the wing-fins flutter.

Inputs: idleBeat 0.3, beat 1 rad/tick; turn rate 15 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.3 rad/tick = 21.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (torso, head)
  wing_left  pivot=[1, 0, -2] abs=[1, -3, -2] rest-rot(deg)=[0, 0, 10]  boxes=1 (wingfin)
  wing_right  pivot=[-1, 0, -2] abs=[-1, -3, -2] rest-rot(deg)=[0, 0, -10]  boxes=1 (wingfin_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -3, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `wing_left` | [1, -3, -2] | zRot | idle |
| `wing_right` | [-1, -3, -2] | zRot | idle |
| `tail` | [0, -3, 3] | yRot | locomotion |
| `tail_fin` | [0, -3, 5] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `tail`, `tail_fin`, `wing_left`, `wing_right` | always (no movement); swimPhase advances at idleBeat 0.30 rad/tick; age-based sways | loop | 21 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 21 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.30+1.00)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 4 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Sunskipper implements CreatureModel.Animator {
    private final ModelPart body, tail, fin, wingL, wingR;

    public Sunskipper(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        fin = tail.getChild("tail_fin");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial));
        body.yRot -= 0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f);
        fin.yRot += 0.6f * a * Mth.sin(p - 1.8f);
        wingL.zRot += 0.25f * Mth.sin(age * 0.3f);
        wingR.zRot -= 0.25f * Mth.sin(age * 0.3f);
    }
}
```

### starhaven:shore_strider

Shore Strider — animator `ShoreStrider` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Shore Strider: a stilted stride (shins fold on the swing), the neck bobbing with each step; feeding, it probes.

Inputs: idleBeat 0.05, beat 1 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -13, 0] abs=[0, -13, 0]  boxes=3 (torso, wing_l, wing_r)
  neck  pivot=[0, -1, -4] abs=[0, -14, -4] rest-rot(deg)=[20, 0, 0]  boxes=1 (neck_feather)
    head  pivot=[0, -7, -1] abs=[0, -21, -5] rest-rot(deg)=[-20, 0, 0]  boxes=3 (skull, bill, crest)
  tail  pivot=[0, -1, 4] abs=[0, -14, 4] rest-rot(deg)=[20, 0, 0]  boxes=1 (plumes)
  leg_left  pivot=[1.2, 2, 0.5] abs=[1.2, -11, 0.5]  boxes=1 (thigh)
    shin_left  pivot=[0, 5, 0] abs=[1.2, -6, 0.5]  boxes=2 (shin, foot)
  leg_right  pivot=[-1.2, 2, 0.5] abs=[-1.2, -11, 0.5]  boxes=1 (thigh_2)
    shin_right  pivot=[0, 5, 0] abs=[-1.2, -6, 0.5]  boxes=2 (shin_2, foot_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -14, -4] | xRot | display, locomotion |
| `head` | [0, -21, -5] | xRot | display |
| `tail` | [0, -14, 4] | yRot | idle |
| `leg_left` | [1.2, -11, 0.5] | xRot | locomotion |
| `shin_left` | [1.2, -6, 0.5] | xRot | locomotion |
| `leg_right` | [-1.2, -11, 0.5] | xRot | locomotion |
| `shin_right` | [-1.2, -6, 0.5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.05+1.00)) |
| `run` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class ShoreStrider implements CreatureModel.Animator {
    private final ModelPart neck, head, tail, legL, legR, shinL, shinR;

    public ShoreStrider(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        legL = body.getChild("leg_left");
        legR = body.getChild("leg_right");
        shinL = legL.getChild("shin_left");
        shinR = legR.getChild("shin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.9f * graze + 0.15f * a * Mth.sin(p * 2);
        head.xRot += 0.4f * graze;
        tail.yRot += 0.12f * Mth.sin(age * 0.1f);
        legL.xRot += 0.5f * a * Mth.sin(p);
        legR.xRot -= 0.5f * a * Mth.sin(p);
        shinL.xRot += 0.6f * a * Math.max(0, Mth.sin(p + 1.2f));
        shinR.xRot += 0.6f * a * Math.max(0, -Mth.sin(p + 1.2f));
    }
}
```

## Obsidian system (Ferrus, Tempest, Infernum) — 6 species

### starhaven:ore_grazer

Ore Grazer — animator `OreGrazer` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ore Grazer: tripod gait on six stubby legs; the head drops to the lichen while it grazes.

Inputs: idleBeat 0.03, beat 0.45 rad/tick; turn rate 8 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -9, 0] abs=[0, -9, 0]  boxes=10 (torso, plate, plate_2, plate_3, nodule, nodule_2, nodule_3, nodule_4, nodule_5, nodule_6)
  head  pivot=[0, 1, -9] abs=[0, -8, -9]  boxes=3 (skull, brow, muzzle)
  leg_l0  pivot=[5.5, 4, -6] abs=[5.5, -5, -6]  boxes=1 (leg)
  leg_r0  pivot=[-5.5, 4, -6] abs=[-5.5, -5, -6]  boxes=1 (leg_2)
  leg_l1  pivot=[5.5, 4, 0] abs=[5.5, -5, 0]  boxes=1 (leg_3)
  leg_r1  pivot=[-5.5, 4, 0] abs=[-5.5, -5, 0]  boxes=1 (leg_4)
  leg_l2  pivot=[5.5, 4, 6] abs=[5.5, -5, 6]  boxes=1 (leg_5)
  leg_r2  pivot=[-5.5, 4, 6] abs=[-5.5, -5, 6]  boxes=1 (leg_6)
  tail  pivot=[0, 0, 9] abs=[0, -9, 9] rest-rot(deg)=[-20, 0, 0]  boxes=1 (tail_plate)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -9, 0] | zRot | locomotion |
| `head` | [0, -8, -9] | xRot | display, idle |
| `leg_l0` | [5.5, -5, -6] | xRot | locomotion |
| `leg_r0` | [-5.5, -5, -6] | xRot | locomotion |
| `leg_l1` | [5.5, -5, 0] | xRot | locomotion |
| `leg_r1` | [-5.5, -5, 0] | xRot | locomotion |
| `leg_l2` | [5.5, -5, 6] | xRot | locomotion |
| `leg_r2` | [-5.5, -5, 6] | xRot | locomotion |
| `tail` | [0, -9, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `body`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | `body`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class OreGrazer implements CreatureModel.Animator {
    private final ModelPart body, head, tail;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public OreGrazer(ModelPart root) {
        body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        head.xRot += 0.55f * graze + 0.05f * Mth.sin(age * 0.05f);
        tail.yRot += 0.2f * Mth.sin(age * 0.06f);
        body.zRot += 0.025f * a * Mth.sin(p);
        for (int i = 0; i < 3; i++) {
            float offL = (i % 2 == 0) ? 0 : Mth.PI, offR = (i % 2 == 0) ? Mth.PI : 0;
            legL[i].xRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.45f * a * Mth.sin(p + offR);
        }
    }
}
```

### starhaven:ferrowing

Ferrowing — animator `Ferrowing` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ferrowing: quick wingbeats; perched on a formation it folds its wings up over its back.

Inputs: idleBeat 0.6, beat 1.3 rad/tick; turn rate 12 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (thorax, head, crest)
  wing_left  pivot=[1.5, -0.5, -1] abs=[1.5, -3.5, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[8, 0, 0] abs=[9.5, -3.5, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-1.5, -0.5, -1] abs=[-1.5, -3.5, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-9.5, -3.5, -1]  boxes=1 (wing_tip_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (tail_fork)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_left_tip` | [9.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_right` | [-1.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_right_tip` | [-9.5, -3.5, -1] | zRot | locomotion, rest |
| `tail` | [0, -3, 3] | xRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.60 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 10 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.60+1.30)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ferrowing implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail;

    public Ferrowing(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), r = rest(e, partial), f = 1 - r;
        float flap = f * (-0.2f - 0.85f * Mth.sin(p)) - 1.2f * r;
        float tip = f * (-0.25f * Mth.sin(p - 0.7f)) - 0.6f * r;
        wingL.zRot += flap;
        wingR.zRot -= flap;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail.xRot += 0.1f * Mth.sin(age * 0.1f);
    }
}
```

### starhaven:storm_skimmer

Storm Skimmer — animator `StormSkimmer` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Storm Skimmer: a glider's slow flex of the wings and a trailing tail with its steering vane.

Inputs: idleBeat 0.25, beat 0.7 rad/tick; turn rate 9 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (core, nose, sail)
  wing_left  pivot=[2, 0, -1] abs=[2, -3, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[8, 0, 0] abs=[10, -3, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-2, 0, -1] abs=[-2, -3, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-10, -3, -1]  boxes=1 (wing_tip_2)
  tail  pivot=[0, 0, 6] abs=[0, -3, 6]  boxes=1 (whip)
    tail_fin  pivot=[0, 0, 9] abs=[0, -3, 15]  boxes=1 (vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [2, -3, -1] | zRot | locomotion |
| `wing_left_tip` | [10, -3, -1] | zRot | locomotion |
| `wing_right` | [-2, -3, -1] | zRot | locomotion |
| `wing_right_tip` | [-10, -3, -1] | zRot | locomotion |
| `tail` | [0, -3, 6] | yRot | idle |
| `tail_fin` | [0, -3, 15] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `tail_fin`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 70 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.25+0.70)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class StormSkimmer implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail, fin;

    public StormSkimmer(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
        fin = tail.getChild("tail_fin");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float flex = 0.1f * Mth.sin(p), tip = 0.22f * Mth.sin(p - 0.6f);
        wingL.zRot += flex;
        wingR.zRot -= flex;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail.yRot += 0.2f * Mth.sin(age * 0.09f);
        fin.yRot += 0.3f * Mth.sin(age * 0.09f - 0.8f);
    }
}
```

### starhaven:coil_snail

Coil Snail — animator `CoilSnail` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Coil Snail: eye stalks sway; hiding, it pulls head and eyes into the shell.

Inputs: idleBeat 0.03, beat 0.35 rad/tick; turn rate 5 deg/tick; display = feed; rest = curl.
Age-driven sways (period in ticks): 0.07 rad/tick = 90.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -2, 0] abs=[0, -2, 0]  boxes=2 (foot, skirt)
  shell  pivot=[0, -1, 1] abs=[0, -3, 1]  boxes=2 (coil, lip)
  head  pivot=[0, 0, -7] abs=[0, -2, -7]  boxes=1 (face)
    eye_left  pivot=[1.5, -2, -2] abs=[1.5, -4, -9] rest-rot(deg)=[15, 0, 15]  boxes=2 (stalk, eye)
    eye_right  pivot=[-1.5, -2, -2] abs=[-1.5, -4, -9] rest-rot(deg)=[15, 0, -15]  boxes=2 (stalk_2, eye_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `shell` | [0, -3, 1] | zRot | locomotion |
| `head` | [0, -2, -7] | xRot, z | rest |
| `eye_left` | [1.5, -4, -9] | xRot | idle, rest |
| `eye_right` | [-1.5, -4, -9] | xRot | idle, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `eye_left`, `eye_right`, `shell` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `shell` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.03+0.35)) |
| `run` | `shell` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | `eye_left`, `eye_right`, `head` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class CoilSnail implements CreatureModel.Animator {
    private final ModelPart head, shell, eyeL, eyeR;

    public CoilSnail(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        shell = body.getChild("shell");
        eyeL = head.getChild("eye_left");
        eyeR = head.getChild("eye_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), r = rest(e, partial);
        head.xRot += 0.6f * r;
        head.z += 3.0f * r;                                   // drawn back under the shell lip
        shell.zRot += 0.04f * a * Mth.sin(p);
        eyeL.xRot += 0.12f * Mth.sin(age * 0.07f) + 1.5f * r;
        eyeR.xRot += 0.12f * Mth.sin(age * 0.07f + 1.3f) + 1.5f * r;
    }
}
```

### starhaven:slag_beetle

Slag Beetle — animator `SlagBeetle` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Slag Beetle: alternating tripods of spiny legs; the head turns now and then.

Inputs: idleBeat 0.05, beat 0.9 rad/tick; turn rate 12 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.08 rad/tick = 79, 0.9 rad/tick = 7.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=2 (elytra, thorax)
  head  pivot=[0, 0, -5] abs=[0, -4, -5]  boxes=3 (skull, mandible, mandible_2)
  leg_l0  pivot=[3, 1, -4.5] abs=[3, -3, -4.5] rest-rot(deg)=[0, -27, 30]  boxes=1 (leg)
  leg_r0  pivot=[-3, 1, -4.5] abs=[-3, -3, -4.5] rest-rot(deg)=[0, 27, -30]  boxes=1 (leg_2)
  leg_l1  pivot=[3, 1, -1.5] abs=[3, -3, -1.5] rest-rot(deg)=[0, -9, 30]  boxes=1 (leg_3)
  leg_r1  pivot=[-3, 1, -1.5] abs=[-3, -3, -1.5] rest-rot(deg)=[0, 9, -30]  boxes=1 (leg_4)
  leg_l2  pivot=[3, 1, 1.5] abs=[3, -3, 1.5] rest-rot(deg)=[0, 9, 30]  boxes=1 (leg_5)
  leg_r2  pivot=[-3, 1, 1.5] abs=[-3, -3, 1.5] rest-rot(deg)=[0, -9, -30]  boxes=1 (leg_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -4, -5] | xRot, yRot | display, idle |
| `leg_l0` | [3, -3, -4.5] | yRot, zRot | locomotion |
| `leg_r0` | [-3, -3, -4.5] | yRot, zRot | locomotion |
| `leg_l1` | [3, -3, -1.5] | yRot, zRot | locomotion |
| `leg_r1` | [-3, -3, -1.5] | yRot, zRot | locomotion |
| `leg_l2` | [3, -3, 1.5] | yRot, zRot | locomotion |
| `leg_r2` | [-3, -3, 1.5] | yRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SlagBeetle implements CreatureModel.Animator {
    private final ModelPart head;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public SlagBeetle(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        // Stage 7F: a territorial warning rears the head and works the mandibles (the seam strobes: see the glow)
        head.xRot += 0.05f * Mth.sin(age * 0.08f) - 0.45f * warn + 0.12f * warn * Mth.sin(age * 0.9f);
        head.yRot += 0.1f * Mth.sin(age * 0.05f) * (1 - warn);
        for (int i = 0; i < 3; i++) {
            float qL = p + (i % 2 == 0 ? 0 : Mth.PI), qR = p + (i % 2 == 0 ? Mth.PI : 0);
            legL[i].yRot += 0.5f * a * Mth.sin(qL);
            legR[i].yRot += 0.5f * a * Mth.sin(qR);
            legL[i].zRot += 0.25f * a * Math.max(0, Mth.cos(qL));
            legR[i].zRot -= 0.25f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

### starhaven:ember_ray

Ember Ray — animator `EmberRay` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ember Ray: slow, deep wingbeats with the tips trailing; the whip tail follows.

Inputs: idleBeat 0.06, beat 0.18 rad/tick; turn rate 4 deg/tick; display = graze; rest = unused.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=4 (disc, head, horn, horn_2)
  wing_left  pivot=[4, 0, -1] abs=[4, -3, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[11, 0, 0] abs=[15, -3, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-4, 0, -1] abs=[-4, -3, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-11, 0, 0] abs=[-15, -3, -1]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 7] abs=[0, -3, 7]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 7] abs=[0, -3, 14]  boxes=1 (tail_end)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [4, -3, -1] | zRot | locomotion |
| `wing_left_tip` | [15, -3, -1] | zRot | locomotion |
| `wing_right` | [-4, -3, -1] | zRot | locomotion |
| `wing_right_tip` | [-15, -3, -1] | zRot | locomotion |
| `tail_1` | [0, -3, 7] | yRot | locomotion |
| `tail_2` | [0, -3, 14] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (2*pi/idleBeat) |
| `fly` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class EmberRay implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public EmberRay(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.1f * Math.min(1, amount(e, partial));
        float w = a * Mth.sin(p), tip = 1.3f * a * Mth.sin(p - 0.7f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.15f * Mth.sin(p * 0.5f - 1.0f);
        tail2.yRot += 0.3f * Mth.sin(p * 0.5f - 1.8f);
    }
}
```

## Nyx system (Noctis, Glacius, Umbra) — 7 species

### starhaven:lumenfly

Lumenfly — animator `Lumenfly` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Lumenfly: a fast wing buzz, a bobbing lantern, twitching antennae.

Inputs: idleBeat 0.25, beat 0.9 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.2 rad/tick = 31, 0.3 rad/tick = 21, 1.6 rad/tick = 4.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (thorax, head)
  abdomen  pivot=[0, 0, 1.5] abs=[0, -3, 1.5] rest-rot(deg)=[10, 0, 0]  boxes=1 (lantern)
  wing_left  pivot=[1, -1, -0.5] abs=[1, -4, -0.5] rest-rot(deg)=[0, 0, -10]  boxes=1 (wing)
  antenna_left  pivot=[0.4, -0.5, -2.8] abs=[0.4, -3.5, -2.8] rest-rot(deg)=[-40, -20, 0]  boxes=1 (antenna)
  wing_right  pivot=[-1, -1, -0.5] abs=[-1, -4, -0.5] rest-rot(deg)=[0, 0, 10]  boxes=1 (wing_2)
  antenna_right  pivot=[-0.4, -0.5, -2.8] abs=[-0.4, -3.5, -2.8] rest-rot(deg)=[-40, 20, 0]  boxes=1 (antenna_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -3, 1.5] | xRot | idle |
| `wing_left` | [1, -4, -0.5] | zRot | idle |
| `antenna_left` | [0.4, -3.5, -2.8] | xRot | idle |
| `wing_right` | [-1, -4, -0.5] | zRot | idle |
| `antenna_right` | [-0.4, -3.5, -2.8] | xRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.90)) |
| `fly_fast` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Lumenfly implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, abdomen, antL, antR;

    public Lumenfly(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        abdomen = body.getChild("abdomen");
        antL = body.getChild("antenna_left");
        antR = body.getChild("antenna_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float buzz = Mth.sin(age * 1.6f);
        wingL.zRot += 0.7f * buzz;
        wingR.zRot -= 0.7f * buzz;
        abdomen.xRot += 0.12f * Mth.sin(age * 0.2f);
        antL.xRot += 0.1f * Mth.sin(age * 0.3f);
        antR.xRot += 0.1f * Mth.sin(age * 0.3f + 1);
    }
}
```

### starhaven:duskhorn

Duskhorn — animator `Duskhorn` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Duskhorn: a diagonal walking gait on long legs; the neck drops to graze (display).

Inputs: idleBeat 0.03, beat 0.55 rad/tick; turn rate 10 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -18, 0] abs=[0, -18, 0]  boxes=2 (torso, belly)
  neck  pivot=[0, -2, -7] abs=[0, -20, -7] rest-rot(deg)=[-38, 0, 0]  boxes=1 (neck_skin)
    head  pivot=[0, 0, -8] abs=[0, -20, -15] rest-rot(deg)=[60, 0, 0]  boxes=2 (skull, muzzle)
      horn_left  pivot=[1.5, -2.5, -2] abs=[1.5, -22.5, -17] rest-rot(deg)=[55, 0, -14]  boxes=1 (horn)
      ear_left  pivot=[2.5, -1.5, -1] abs=[2.5, -21.5, -16] rest-rot(deg)=[0, 0, -50]  boxes=1 (ear)
      horn_right  pivot=[-1.5, -2.5, -2] abs=[-1.5, -22.5, -17] rest-rot(deg)=[55, 0, 14]  boxes=1 (horn_2)
      ear_right  pivot=[-2.5, -1.5, -1] abs=[-2.5, -21.5, -16] rest-rot(deg)=[0, 0, 50]  boxes=1 (ear_2)
  leg_l0  pivot=[2.5, 4, -6] abs=[2.5, -14, -6]  boxes=1 (thigh)
    shin_l0  pivot=[0, 7, 0] abs=[2.5, -7, -6]  boxes=1 (shin)
  leg_r0  pivot=[-2.5, 4, -6] abs=[-2.5, -14, -6]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 7, 0] abs=[-2.5, -7, -6]  boxes=1 (shin_2)
  leg_l1  pivot=[2.5, 4, 6] abs=[2.5, -14, 6]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 7, 0] abs=[2.5, -7, 6]  boxes=1 (shin_3)
  leg_r1  pivot=[-2.5, 4, 6] abs=[-2.5, -14, 6]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 7, 0] abs=[-2.5, -7, 6]  boxes=1 (shin_4)
  tail  pivot=[0, -2, 8] abs=[0, -20, 8] rest-rot(deg)=[-30, 0, 0]  boxes=1 (tail_skin)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -20, -7] | xRot | display, idle |
| `head` | [0, -20, -15] | xRot | display |
| `leg_l0` | [2.5, -14, -6] | xRot | locomotion |
| `shin_l0` | [2.5, -7, -6] | xRot | locomotion |
| `leg_r0` | [-2.5, -14, -6] | xRot | locomotion |
| `shin_r0` | [-2.5, -7, -6] | xRot | locomotion |
| `leg_l1` | [2.5, -14, 6] | xRot | locomotion |
| `shin_l1` | [2.5, -7, 6] | xRot | locomotion |
| `leg_r1` | [-2.5, -14, 6] | xRot | locomotion |
| `shin_r1` | [-2.5, -7, 6] | xRot | locomotion |
| `tail` | [0, -20, 8] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `neck`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 11 ticks at amount 1 (2*pi/(0.03+0.55)) |
| `run` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Duskhorn implements CreatureModel.Animator {
    private final ModelPart neck, head, tail;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], shinL = new ModelPart[2], shinR = new ModelPart[2];

    public Duskhorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.05f * Mth.sin(age * 0.05f) + 0.9f * graze;
        head.xRot += 0.35f * graze;
        tail.yRot += 0.3f * Mth.sin(age * 0.08f);
        for (int i = 0; i < 2; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].xRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.45f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.35f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.35f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

### starhaven:gloomstalker

Gloomstalker — animator `Gloomstalker` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Gloomstalker: a splayed tripod gait; the warning (display) raises and spreads the frill and shakes the rattle.

Inputs: idleBeat 0.04, beat 0.7 rad/tick; turn rate 12 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105, 1.5 rad/tick = 4.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -7, 0] abs=[0, -7, 0]  boxes=5 (torso, plate, plate_2, plate_3, plate_4)
  head  pivot=[0, 0, -7] abs=[0, -7, -7]  boxes=2 (skull, jaw)
  frill  pivot=[0, -2, -5] abs=[0, -9, -5] rest-rot(deg)=[-75, 0, 0]  boxes=1 (frill_fan)
  leg_l0  pivot=[4, 1, -5] abs=[4, -6, -5] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper)
    foot_l0  pivot=[4, 0, 0] abs=[8, -6, -5] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot)
  leg_r0  pivot=[-4, 1, -5] abs=[-4, -6, -5] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_2)
    foot_r0  pivot=[-4, 0, 0] abs=[-8, -6, -5] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_2)
  leg_l1  pivot=[4, 1, 0] abs=[4, -6, 0] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper_3)
    foot_l1  pivot=[4, 0, 0] abs=[8, -6, 0] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot_3)
  leg_r1  pivot=[-4, 1, 0] abs=[-4, -6, 0] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_4)
    foot_r1  pivot=[-4, 0, 0] abs=[-8, -6, 0] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_4)
  leg_l2  pivot=[4, 1, 5] abs=[4, -6, 5] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper_5)
    foot_l2  pivot=[4, 0, 0] abs=[8, -6, 5] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot_5)
  leg_r2  pivot=[-4, 1, 5] abs=[-4, -6, 5] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_6)
    foot_r2  pivot=[-4, 0, 0] abs=[-8, -6, 5] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_6)
  tail_1  pivot=[0, 0, 7] abs=[0, -7, 7] rest-rot(deg)=[10, 0, 0]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 6] abs=[0, -7, 13] rest-rot(deg)=[25, 0, 0]  boxes=1 (rattle)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -7, -7] | xRot, yRot | display, idle |
| `frill` | [0, -9, -5] | xRot | display |
| `leg_l0` | [4, -6, -5] | yRot | locomotion |
| `leg_r0` | [-4, -6, -5] | yRot | locomotion |
| `leg_l1` | [4, -6, 0] | yRot | locomotion |
| `leg_r1` | [-4, -6, 0] | yRot | locomotion |
| `leg_l2` | [4, -6, 5] | yRot | locomotion |
| `leg_r2` | [-4, -6, 5] | yRot | locomotion |
| `tail_1` | [0, -7, 7] | xRot, yRot | display, idle |
| `tail_2` | [0, -7, 13] | xRot, yRot | display, idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.04+0.70)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `frill`, `head`, `tail_1`, `tail_2` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `frill`, `head`, `tail_1`, `tail_2` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Gloomstalker implements CreatureModel.Animator {
    private final ModelPart head, frill, tail1, tail2;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public Gloomstalker(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        frill = body.getChild("frill");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        frill.xRot -= 1.25f * warn;
        head.xRot -= 0.2f * warn;
        head.yRot += 0.1f * Mth.sin(age * 0.05f);
        tail1.xRot += 0.3f * warn;
        tail1.yRot += 0.15f * Mth.sin(age * 0.06f);
        tail2.xRot += 0.2f * warn;
        tail2.yRot += 0.25f * warn * Mth.sin(age * 1.5f) + 0.2f * Mth.sin(age * 0.06f - 0.5f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.5f * a * Mth.sin(p + offR);
        }
    }
}
```

### starhaven:nocturne

Nocturne — animator `Nocturne` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Nocturne: the bell pulses (thrust follows the pulse), the veils flare with it, the arms trail and sway.

Inputs: idleBeat 0.03, beat 0.06 rad/tick; turn rate 2 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.04 rad/tick = 157.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -32, 0] abs=[0, -32, 0]  boxes=4 (bell, dome, crown, core)
  veil_0  pivot=[0, 5, 15] abs=[0, -27, 15]  boxes=1 (sheet)
  veil_1  pivot=[10.61, 5, 10.61] abs=[10.61, -27, 10.61] rest-rot(deg)=[0, 45, 0]  boxes=1 (sheet_2)
  veil_2  pivot=[15, 5, 0] abs=[15, -27, 0] rest-rot(deg)=[0, 90, 0]  boxes=1 (sheet_3)
  veil_3  pivot=[10.61, 5, -10.61] abs=[10.61, -27, -10.61] rest-rot(deg)=[0, 135, 0]  boxes=1 (sheet_4)
  veil_4  pivot=[0, 5, -15] abs=[0, -27, -15] rest-rot(deg)=[0, 180, 0]  boxes=1 (sheet_5)
  veil_5  pivot=[-10.61, 5, -10.61] abs=[-10.61, -27, -10.61] rest-rot(deg)=[0, 225, 0]  boxes=1 (sheet_6)
  veil_6  pivot=[-15, 5, 0] abs=[-15, -27, 0] rest-rot(deg)=[0, 270, 0]  boxes=1 (sheet_7)
  veil_7  pivot=[-10.61, 5, 10.61] abs=[-10.61, -27, 10.61] rest-rot(deg)=[0, 315, 0]  boxes=1 (sheet_8)
  arm_0  pivot=[4, 5, 4] abs=[4, -27, 4]  boxes=1 (strand)
  arm_1  pivot=[-4, 5, 4] abs=[-4, -27, 4]  boxes=1 (strand_2)
  arm_2  pivot=[4, 5, -4] abs=[4, -27, -4]  boxes=1 (strand_3)
  arm_3  pivot=[-4, 5, -4] abs=[-4, -27, -4]  boxes=1 (strand_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -32, 0] | xScale, yScale | locomotion |
| `arm_0` | [4, -27, 4] | xRot, zRot | idle |
| `arm_1` | [-4, -27, 4] | xRot, zRot | idle |
| `arm_2` | [4, -27, -4] | xRot, zRot | idle |
| `arm_3` | [-4, -27, -4] | xRot, zRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_0`, `arm_1`, `arm_2`, `arm_3`, `body` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `fly` | `body` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 70 ticks at amount 1 (2*pi/(0.03+0.06)) |
| `fly_fast` | `body` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 62 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Nocturne implements CreatureModel.Animator {
    private final ModelPart body;
    private final ModelPart[] veils = new ModelPart[8], arms = new ModelPart[4];

    public Nocturne(ModelPart root) {
        body = root.getChild("body");
        for (int k = 0; k < 8; k++) veils[k] = body.getChild("veil_" + k);
        for (int k = 0; k < 4; k++) arms[k] = body.getChild("arm_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        body.xScale = body.zScale = 1 - 0.04f * pulse;
        body.yScale = 1 + 0.03f * pulse;
        for (ModelPart v : veils) v.xRot -= 0.15f + 0.25f * pulse;
        for (int k = 0; k < 4; k++) {
            arms[k].xRot += 0.1f * Mth.sin(age * 0.04f + k);
            arms[k].zRot += 0.08f * Mth.cos(age * 0.03f + k);
        }
    }
}
```

### starhaven:rimeback

Rimeback — animator `Rimeback` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Rimeback: a steady four-legged walk; the head drops to scrape for lichen (display).

Inputs: idleBeat 0.03, beat 0.45 rad/tick; turn rate 9 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -15, 0] abs=[0, -15, 0]  boxes=6 (torso, fringe, spine, spine_2, spine_3, spine_4)
  head  pivot=[0, -1, -9] abs=[0, -16, -9] rest-rot(deg)=[-25, 0, 0]  boxes=3 (skull, muzzle, forelock)
    horn_left  pivot=[3, -2, -3] abs=[3, -18, -12] rest-rot(deg)=[0, 0, 20]  boxes=1 (horn)
    horn_right  pivot=[-3, -2, -3] abs=[-3, -18, -12] rest-rot(deg)=[0, 0, -20]  boxes=1 (horn_2)
  leg_l0  pivot=[3.2, 5, -6] abs=[3.2, -10, -6]  boxes=1 (thigh)
    shin_l0  pivot=[0, 5, 0] abs=[3.2, -5, -6]  boxes=1 (shin)
  leg_r0  pivot=[-3.2, 5, -6] abs=[-3.2, -10, -6]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 5, 0] abs=[-3.2, -5, -6]  boxes=1 (shin_2)
  leg_l1  pivot=[3.2, 5, 6] abs=[3.2, -10, 6]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 5, 0] abs=[3.2, -5, 6]  boxes=1 (shin_3)
  leg_r1  pivot=[-3.2, 5, 6] abs=[-3.2, -10, 6]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 5, 0] abs=[-3.2, -5, 6]  boxes=1 (shin_4)
  tail  pivot=[0, -2, 9] abs=[0, -17, 9] rest-rot(deg)=[-40, 0, 0]  boxes=1 (tail_tuft)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -16, -9] | xRot | display, idle |
| `leg_l0` | [3.2, -10, -6] | xRot | locomotion |
| `shin_l0` | [3.2, -5, -6] | xRot | locomotion |
| `leg_r0` | [-3.2, -10, -6] | xRot | locomotion |
| `shin_r0` | [-3.2, -5, -6] | xRot | locomotion |
| `leg_l1` | [3.2, -10, 6] | xRot | locomotion |
| `shin_l1` | [3.2, -5, 6] | xRot | locomotion |
| `leg_r1` | [-3.2, -10, 6] | xRot | locomotion |
| `shin_r1` | [-3.2, -5, 6] | xRot | locomotion |
| `tail` | [0, -17, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Rimeback implements CreatureModel.Animator {
    private final ModelPart head, tail;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], shinL = new ModelPart[2], shinR = new ModelPart[2];

    public Rimeback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        head.xRot += 0.6f * graze + 0.05f * Mth.sin(age * 0.05f);
        tail.yRot += 0.3f * Mth.sin(age * 0.1f);
        for (int i = 0; i < 2; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].xRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.5f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

### starhaven:icewisp

Icewisp — animator `Icewisp` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Icewisp: fluttering fin-wings, a swaying crest and streamer.

Inputs: idleBeat 0.2, beat 0.8 rad/tick; turn rate 12 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.2 rad/tick = 31, 0.25 rad/tick = 25, 0.3 rad/tick = 21, 0.9 rad/tick = 7.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3.5, 0] abs=[0, -3.5, 0]  boxes=2 (shell, core)
  fin_left  pivot=[2, 0, 0] abs=[2, -3.5, 0]  boxes=1 (fin)
  fin_right  pivot=[-2, 0, 0] abs=[-2, -3.5, 0]  boxes=1 (fin_2)
  fin_top  pivot=[0, -2, 0] abs=[0, -5.5, 0]  boxes=1 (crest)
  streamer  pivot=[0, 0, 2] abs=[0, -3.5, 2]  boxes=1 (tail)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `fin_left` | [2, -3.5, 0] | zRot | idle |
| `fin_right` | [-2, -3.5, 0] | zRot | idle |
| `fin_top` | [0, -5.5, 0] | yRot | idle |
| `streamer` | [0, -3.5, 2] | xRot, yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `fin_left`, `fin_right`, `fin_top`, `streamer` | always (no movement); swimPhase advances at idleBeat 0.20 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 31 ticks) |
| `fly` | `fin_left`, `fin_right`, `fin_top`, `streamer` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.20+0.80)) |
| `fly_fast` | `fin_left`, `fin_right`, `fin_top`, `streamer` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Icewisp implements CreatureModel.Animator {
    private final ModelPart finL, finR, finTop, streamer;

    public Icewisp(ModelPart root) {
        ModelPart body = root.getChild("body");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
        finTop = body.getChild("fin_top");
        streamer = body.getChild("streamer");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float f = Mth.sin(age * 0.9f);
        finL.zRot += 0.6f * f;
        finR.zRot -= 0.6f * f;
        finTop.yRot += 0.2f * Mth.sin(age * 0.3f);
        streamer.xRot += 0.15f * Mth.sin(age * 0.25f);
        streamer.yRot += 0.25f * Mth.sin(age * 0.2f);
    }
}
```

### starhaven:voidskate

Voidskate — animator `Voidskate` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Voidskate: slow undulating wingbeats (the tips lag), a whip tail.

Inputs: idleBeat 0.08, beat 0.3 rad/tick; turn rate 6 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (disc, snout)
  wing_left  pivot=[3, 0, 0] abs=[3, -3, 0]  boxes=1 (wing)
    wing_left_tip  pivot=[7, 0, 0] abs=[10, -3, 0]  boxes=1 (wing_tip)
  wing_right  pivot=[-3, 0, 0] abs=[-3, -3, 0]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-7, 0, 0] abs=[-10, -3, 0]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 6] abs=[0, -3, 6]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 8] abs=[0, -3, 14]  boxes=1 (tail_b)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [3, -3, 0] | zRot | locomotion |
| `wing_left_tip` | [10, -3, 0] | zRot | locomotion |
| `wing_right` | [-3, -3, 0] | zRot | locomotion |
| `wing_right_tip` | [-10, -3, 0] | zRot | locomotion |
| `tail_1` | [0, -3, 6] | yRot | idle |
| `tail_2` | [0, -3, 14] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Voidskate implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public Voidskate(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float w = 0.25f * Mth.sin(p), tip = 0.4f * Mth.sin(p - 0.8f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.2f * Mth.sin(age * 0.08f);
        tail2.yRot += 0.35f * Mth.sin(age * 0.08f - 0.7f);
    }
}
```

## Stage 7F hunters (Infernum, Umbra) — 2 species

### starhaven:scorchback

Scorchback — animator `Scorchback` (`src/main/java/com/starhaven/client/wildlife/WildlifeCreatures.java`). Scorchback: a tripod gait; hunting raises the crest, drops the jaw on the glowing maw and lowers the head.

Inputs: idleBeat 0.04, beat 0.8 rad/tick; turn rate 12 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -8, 0] abs=[0, -8, 0]  boxes=5 (torso, plate_0, plate_1, plate_2, plate_3)
  crest  pivot=[0, -4, -6] abs=[0, -12, -6] rest-rot(deg)=[-72, 0, 0]  boxes=1 (spines)
  head  pivot=[0, 0, -8] abs=[0, -8, -8]  boxes=2 (skull, snout)
    jaw  pivot=[0, 1.5, -1] abs=[0, -6.5, -9]  boxes=1 (jaw_box)
  leg_l0  pivot=[4.5, 2, -5] abs=[4.5, -6, -5]  boxes=1 (upper)
    foot_l0  pivot=[3, 0, 0] abs=[7.5, -6, -5]  boxes=1 (foot)
  leg_r0  pivot=[-4.5, 2, -5] abs=[-4.5, -6, -5]  boxes=1 (upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-7.5, -6, -5]  boxes=1 (foot_2)
  leg_l1  pivot=[4.5, 2, 0] abs=[4.5, -6, 0]  boxes=1 (upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[7.5, -6, 0]  boxes=1 (foot_3)
  leg_r1  pivot=[-4.5, 2, 0] abs=[-4.5, -6, 0]  boxes=1 (upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-7.5, -6, 0]  boxes=1 (foot_4)
  leg_l2  pivot=[4.5, 2, 5] abs=[4.5, -6, 5]  boxes=1 (upper_5)
    foot_l2  pivot=[3, 0, 0] abs=[7.5, -6, 5]  boxes=1 (foot_5)
  leg_r2  pivot=[-4.5, 2, 5] abs=[-4.5, -6, 5]  boxes=1 (upper_6)
    foot_r2  pivot=[-3, 0, 0] abs=[-7.5, -6, 5]  boxes=1 (foot_6)
  tail_1  pivot=[0, 0, 8] abs=[0, -8, 8] rest-rot(deg)=[12, 0, 0]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 7] abs=[0, -8, 15] rest-rot(deg)=[10, 0, 0]  boxes=1 (tail_b)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `crest` | [0, -12, -6] | xRot | display |
| `head` | [0, -8, -8] | xRot, yRot | display, idle |
| `jaw` | [0, -6.5, -9] | xRot | display, idle |
| `leg_l0` | [4.5, -6, -5] | yRot | locomotion |
| `leg_r0` | [-4.5, -6, -5] | yRot | locomotion |
| `leg_l1` | [4.5, -6, 0] | yRot | locomotion |
| `leg_r1` | [-4.5, -6, 0] | yRot | locomotion |
| `leg_l2` | [4.5, -6, 5] | yRot | locomotion |
| `leg_r2` | [-4.5, -6, 5] | yRot | locomotion |
| `tail_1` | [0, -8, 8] | xRot, yRot | display, locomotion |
| `tail_2` | [0, -8, 15] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `jaw`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.80)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `crest`, `head`, `jaw`, `tail_1` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `crest`, `head`, `jaw`, `tail_1` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Scorchback implements CreatureModel.Animator {
    private final ModelPart head, jaw, crest, tail1, tail2;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public Scorchback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        crest = body.getChild("crest");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), hunt = display(e, partial);
        crest.xRot -= 1.1f * hunt;
        jaw.xRot += 0.55f * hunt + 0.05f * Mth.sin(age * 0.07f);
        head.xRot += 0.15f * hunt;
        head.yRot += 0.08f * Mth.sin(age * 0.05f);
        tail1.xRot += 0.1f * hunt;
        tail1.yRot += 0.2f * Mth.sin(p * 0.5f);
        tail2.yRot += 0.3f * Mth.sin(p * 0.5f - 0.6f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.45f * a * Mth.sin(p + offR);
        }
    }
}
```

### starhaven:riftcrawler

Riftcrawler — animator `Riftcrawler` (`src/main/java/com/starhaven/client/wildlife/WildlifeCreatures.java`). Riftcrawler: long legs swing and lift; to strike it raises its forelimbs and opens the blades.

Inputs: idleBeat 0.04, beat 0.9 rad/tick; turn rate 14 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -10, 0] abs=[0, -10, 0]  boxes=1 (thorax)
  abdomen  pivot=[0, -0.5, 5] abs=[0, -10.5, 5] rest-rot(deg)=[15, 0, 0]  boxes=1 (abdomen_box)
  head  pivot=[0, 0, -5] abs=[0, -10, -5]  boxes=2 (head_box, mandibles)
  arm_left  pivot=[2.2, 1, -4] abs=[2.2, -9, -4] rest-rot(deg)=[40, 0, 0]  boxes=1 (arm_box)
    blade_left  pivot=[0, 0, -6] abs=[2.2, -9, -10] rest-rot(deg)=[-150, 0, 0]  boxes=1 (blade_box)
  arm_right  pivot=[-2.2, 1, -4] abs=[-2.2, -9, -4] rest-rot(deg)=[40, 0, 0]  boxes=1 (arm_box_2)
    blade_right  pivot=[0, 0, -6] abs=[-2.2, -9, -10] rest-rot(deg)=[-150, 0, 0]  boxes=1 (blade_box_2)
  leg_l0  pivot=[3, 0, -3] abs=[3, -10, -3]  boxes=1 (upper)
    shin_l0  pivot=[6, 0, 0] abs=[9, -10, -3]  boxes=1 (shin)
  leg_r0  pivot=[-3, 0, -3] abs=[-3, -10, -3]  boxes=1 (upper_2)
    shin_r0  pivot=[-6, 0, 0] abs=[-9, -10, -3]  boxes=1 (shin_2)
  leg_l1  pivot=[3, 0, 0.5] abs=[3, -10, 0.5]  boxes=1 (upper_3)
    shin_l1  pivot=[6, 0, 0] abs=[9, -10, 0.5]  boxes=1 (shin_3)
  leg_r1  pivot=[-3, 0, 0.5] abs=[-3, -10, 0.5]  boxes=1 (upper_4)
    shin_r1  pivot=[-6, 0, 0] abs=[-9, -10, 0.5]  boxes=1 (shin_4)
  leg_l2  pivot=[3, 0, 4] abs=[3, -10, 4]  boxes=1 (upper_5)
    shin_l2  pivot=[6, 0, 0] abs=[9, -10, 4]  boxes=1 (shin_5)
  leg_r2  pivot=[-3, 0, 4] abs=[-3, -10, 4]  boxes=1 (upper_6)
    shin_r2  pivot=[-6, 0, 0] abs=[-9, -10, 4]  boxes=1 (shin_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -10.5, 5] | xRot | idle |
| `head` | [0, -10, -5] | xRot | display |
| `arm_left` | [2.2, -9, -4] | xRot | display |
| `blade_left` | [2.2, -9, -10] | xRot | display |
| `arm_right` | [-2.2, -9, -4] | xRot | display |
| `blade_right` | [-2.2, -9, -10] | xRot | display |
| `leg_l0` | [3, -10, -3] | yRot | locomotion |
| `shin_l0` | [9, -10, -3] | xRot | locomotion |
| `leg_r0` | [-3, -10, -3] | yRot | locomotion |
| `shin_r0` | [-9, -10, -3] | xRot | locomotion |
| `leg_l1` | [3, -10, 0.5] | yRot | locomotion |
| `shin_l1` | [9, -10, 0.5] | xRot | locomotion |
| `leg_r1` | [-3, -10, 0.5] | yRot | locomotion |
| `shin_r1` | [-9, -10, 0.5] | xRot | locomotion |
| `leg_l2` | [3, -10, 4] | yRot | locomotion |
| `shin_l2` | [9, -10, 4] | xRot | locomotion |
| `leg_r2` | [-3, -10, 4] | yRot | locomotion |
| `shin_r2` | [-9, -10, 4] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.90)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `arm_left`, `arm_right`, `blade_left`, `blade_right`, `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `arm_left`, `arm_right`, `blade_left`, `blade_right`, `head` | NEW (not synced today): one bite/rake per hit; the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Riftcrawler implements CreatureModel.Animator {
    private final ModelPart head, abdomen, armL, armR, bladeL, bladeR;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3], shinL = new ModelPart[3], shinR = new ModelPart[3];

    public Riftcrawler(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        armL = body.getChild("arm_left");
        armR = body.getChild("arm_right");
        bladeL = armL.getChild("blade_left");
        bladeR = armR.getChild("blade_right");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), strike = display(e, partial);
        armL.xRot -= 0.9f * strike;
        armR.xRot -= 0.9f * strike;
        bladeL.xRot -= 0.9f * strike;
        bladeR.xRot -= 0.9f * strike;
        head.xRot -= 0.15f * strike;
        abdomen.xRot += 0.08f * Mth.sin(age * 0.08f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.4f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.4f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.25f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.25f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```
