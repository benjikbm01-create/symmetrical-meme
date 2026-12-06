package com.starhaven.client.ancient;

import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.entity.BastionEngine;
import com.starhaven.ancient.entity.GyreWarden;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.entity.Sentinel;
import com.starhaven.client.creature.CreatureModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * How the ancient guardians move (client only): every formula adds to the generated rest pose
 * ({@link AncientGeometry}). Each wind-up is drawn from the synced attack and the time since it began, so what a
 * player sees is exactly the warning the server gives — the arm rising before a slam, the crouch before a ring, the
 * head thrown back before a spit, the rings spinning up before a volley.
 */
public final class AncientAnimations {

    private AncientAnimations() {}

    static float ramp(float t, float over) {
        return Mth.clamp(t / over, 0, 1);
    }

    // ------------------------------------------------------------------ the sentinel
    public static final class SentinelAnim implements CreatureModel.Animator {
        private final ModelPart body, head;
        private final ModelPart[] legs = new ModelPart[4], shins = new ModelPart[4];

        public SentinelAnim(ModelPart root) {
            body = root.getChild("body");
            head = body.getChild("head");
            String[] k = {"fl", "fr", "bl", "br"};
            for (int i = 0; i < 4; i++) {
                legs[i] = body.getChild("leg_" + k[i]);
                shins[i] = legs[i].getChild("shin_" + k[i]);
            }
        }

        @Override
        public void animate(Mob e, float partial, float age) {
            Sentinel s = (Sentinel) e;
            float pos = e.walkAnimation.position(partial), amt = Math.min(1, e.walkAnimation.speed(partial) * 1.5f);
            float t = s.tickCount - s.clientStateStart + partial;
            for (int i = 0; i < 4; i++) {
                float ph = (i == 0 || i == 3) ? 0 : Mth.PI;
                legs[i].xRot += Mth.sin(pos * 0.9f + ph) * 0.6f * amt;
                shins[i].xRot += Math.max(0, Mth.sin(pos * 0.9f + ph + 1)) * 0.4f * amt;
            }
            switch (s.state()) {
                case Sentinel.DORMANT -> {
                    body.y += 4;
                    head.xRot += 0.5f;
                    for (int i = 0; i < 4; i++) legs[i].zRot += (i % 2 == 0 ? 1 : -1) * 0.5f;
                }
                case Sentinel.CHARGING -> {
                    float k = ramp(t, Sentinel.CHARGE);
                    body.y += 2.5f * k;
                    head.xRot -= 0.25f * k;
                    body.zRot += Mth.sin(age * 2.5f) * 0.03f * k;
                    for (int i = 0; i < 4; i++) shins[i].xRot += (i < 2 ? -0.5f : 0.5f) * k;
                }
                case Sentinel.LEAPING -> {
                    for (int i = 0; i < 4; i++) legs[i].xRot += i < 2 ? -0.9f : 0.9f;
                    head.xRot -= 0.3f;
                }
                case Sentinel.STUNNED -> {
                    body.y += 2;
                    head.xRot += 0.6f;
                    body.zRot += Mth.sin(age * 1.7f) * 0.12f;
                }
                default -> head.yRot += Mth.sin(age * 0.05f) * 0.3f;
            }
        }
    }

    // ------------------------------------------------------------------ the first great guardian
    public static final class BastionAnim implements CreatureModel.Animator {
        private final ModelPart hips, legL, legR, shinL, shinR, torso, plateL, plateR, head, armL, armR, foreL, foreR;

        public BastionAnim(ModelPart root) {
            hips = root.getChild("hips");
            legL = hips.getChild("leg_l");
            legR = hips.getChild("leg_r");
            shinL = legL.getChild("shin_l");
            shinR = legR.getChild("shin_r");
            torso = hips.getChild("torso");
            plateL = torso.getChild("plate_l");
            plateR = torso.getChild("plate_r");
            head = torso.getChild("head");
            armL = torso.getChild("arm_l");
            armR = torso.getChild("arm_r");
            foreL = armL.getChild("fore_l");
            foreR = armR.getChild("fore_r");
        }

        @Override
        public void animate(Mob e, float partial, float age) {
            AncientGuardian g = (AncientGuardian) e;
            float pos = e.walkAnimation.position(partial), amt = Math.min(1, e.walkAnimation.speed(partial) * 2);
            legL.xRot += Mth.sin(pos * 0.5f) * 0.45f * amt;
            legR.xRot -= Mth.sin(pos * 0.5f) * 0.45f * amt;
            shinL.xRot += Math.max(0, Mth.sin(pos * 0.5f + 1)) * 0.5f * amt;
            shinR.xRot += Math.max(0, -Mth.sin(pos * 0.5f + 1)) * 0.5f * amt;
            hips.y += Math.abs(Mth.cos(pos * 0.5f)) * 1.2f * amt;
            armL.xRot -= Mth.sin(pos * 0.5f) * 0.25f * amt;
            armR.xRot += Mth.sin(pos * 0.5f) * 0.25f * amt;
            torso.yRot += Mth.sin(age * 0.03f) * 0.04f;
            float t = g.clientAttackTime(partial);
            switch (g.attack()) {
                case BastionEngine.SLAM -> {
                    // the right arm climbs over the head through the whole wind-up, then falls at once
                    float k = ramp(t, BastionEngine.SLAM_WINDUP - 2);
                    armR.xRot -= 2.7f * k;
                    foreR.xRot -= 0.4f * k;
                    torso.xRot -= 0.15f * k;
                    torso.yRot += 0.25f * k;
                }
                case BastionEngine.STUCK -> {
                    armR.xRot -= 0.9f;
                    foreR.xRot -= 0.2f;
                    torso.xRot += 0.35f;
                    hips.y += 3;
                    torso.zRot += Mth.sin(age * 2.2f) * 0.02f;
                }
                case BastionEngine.WAVE -> {
                    float k = ramp(t, BastionEngine.WAVE_WINDUP);
                    if (t < BastionEngine.WAVE_WINDUP) {
                        hips.y += 4 * k;
                        armL.zRot += 0.9f * k;
                        armR.zRot -= 0.9f * k;
                        head.xRot -= 0.3f * k;
                        torso.zRot += Mth.sin(age * 3f) * 0.015f * k;
                    } else {
                        float r = 1 - ramp(t - BastionEngine.WAVE_WINDUP, 6);
                        hips.y += 4 * r;
                        armL.xRot += 0.5f * r;
                        armR.xRot += 0.5f * r;
                    }
                }
                case BastionEngine.VENT -> {
                    head.xRot += 0.3f;
                    hips.y += 1;
                }
                case BastionEngine.SPIN -> {
                    float k = ramp(t, BastionEngine.SPIN_WINDUP);
                    armL.zRot += 1.3f * k;
                    armR.zRot -= 1.3f * k;
                    torso.yRot += -0.6f * k + (t > BastionEngine.SPIN_WINDUP - 4 ? (t - BastionEngine.SPIN_WINDUP + 4) * 0.9f : 0);
                }
                case BastionEngine.CALL -> {
                    head.xRot -= 0.6f;
                    armL.zRot += 0.6f;
                    armR.zRot -= 0.6f;
                }
                default -> {}
            }
            if (g.exposed()) {
                plateL.yRot += 0.9f;
                plateR.yRot -= 0.9f;
            }
        }
    }

    // ------------------------------------------------------------------ the second great guardian
    public static final class MawAnim implements CreatureModel.Animator {
        private final ModelPart body, head, jawL, jawR, tail;
        private final ModelPart[] segs = new ModelPart[4];

        public MawAnim(ModelPart root) {
            body = root.getChild("body");
            head = body.getChild("head");
            jawL = head.getChild("jaw_l");
            jawR = head.getChild("jaw_r");
            ModelPart p = body;
            for (int i = 0; i < 4; i++) {
                p = p.getChild("seg_" + (i + 1));
                segs[i] = p;
            }
            tail = p.getChild("tail");
        }

        @Override
        public void animate(Mob e, float partial, float age) {
            AncientGuardian g = (AncientGuardian) e;
            float amt = Math.min(1, e.walkAnimation.speed(partial) * 2), pos = e.walkAnimation.position(partial);
            float wave = 0.08f + 0.18f * amt;
            for (int i = 0; i < 4; i++) segs[i].yRot += Mth.sin(age * 0.12f + pos * 0.4f - i * 0.9f) * wave;
            tail.yRot += Mth.sin(age * 0.12f + pos * 0.4f - 4 * 0.9f) * wave * 1.3f;
            float gape = 0.08f + 0.05f * Mth.sin(age * 0.2f);
            float t = g.clientAttackTime(partial);
            switch (g.attack()) {
                case Hollowmaw.SPIT -> {
                    float k = t < Hollowmaw.SPIT_WINDUP ? ramp(t, Hollowmaw.SPIT_WINDUP) : 1 - ramp(t - Hollowmaw.SPIT_WINDUP, 6);
                    head.xRot -= 0.55f * k;
                    body.xRot -= 0.15f * k;
                    gape += 0.6f * k;
                }
                case Hollowmaw.LUNGE -> {
                    if (t < Hollowmaw.LUNGE_WINDUP) {
                        float k = ramp(t, Hollowmaw.LUNGE_WINDUP);
                        head.xRot -= 0.35f * k;
                        head.z += 3 * k;
                        gape += 0.8f * k;
                    } else if (t < Hollowmaw.LUNGE_WINDUP + Hollowmaw.LUNGE_DASH) {
                        head.z -= 3;
                        gape += 0.1f;
                    }
                }
                case Hollowmaw.BURROW -> {
                    float k = ramp(t, Hollowmaw.SINK);
                    body.xRot += 0.5f * k;
                    head.xRot += 0.3f * k;
                }
                case Hollowmaw.DAZED -> {
                    head.xRot += 0.35f;
                    head.zRot += Mth.sin(age * 0.25f) * 0.15f;
                    gape += 0.35f;
                }
                default -> {}
            }
            jawL.yRot -= gape;
            jawR.yRot += gape;
        }
    }

    // ------------------------------------------------------------------ the third great guardian
    public static final class GyreAnim implements CreatureModel.Animator {
        private final ModelPart body, ringA, ringB, ringC, core;
        private final ModelPart[] plates = new ModelPart[6];
        private static final float[][] OUT = {{0, -1, 0}, {0, 1, 0}, {-1, 0, 0}, {1, 0, 0}, {0, 0, 1}, {0, 0, -1}};

        public GyreAnim(ModelPart root) {
            body = root.getChild("body");
            ringA = body.getChild("ring_a");
            ringB = body.getChild("ring_b");
            ringC = body.getChild("ring_c");
            core = body.getChild("core");
            for (int i = 0; i < 6; i++) plates[i] = body.getChild("plate_" + i);
        }

        @Override
        public void animate(Mob e, float partial, float age) {
            AncientGuardian g = (AncientGuardian) e;
            float t = g.clientAttackTime(partial);
            float spin = 1;
            switch (g.attack()) {
                case GyreWarden.VOLLEY -> spin = 1 + 3 * ramp(t, GyreWarden.VOLLEY_WINDUP);
                case GyreWarden.PULSE -> spin = -(1 + 5 * ramp(t, GyreWarden.PULSE_WINDUP));
                case GyreWarden.COOL, GyreWarden.OPEN -> spin = 0.25f;
                case GyreWarden.SWEEP -> spin = 2 + 4 * ramp(t, GyreWarden.SWEEP_WINDUP);
                default -> {}
            }
            float a = age * 0.04f * Math.abs(spin) * Math.signum(spin);
            ringA.yRot += a;
            ringB.zRot += a * 0.8f;
            ringC.xRot += a * 0.6f;
            body.yRot += age * 0.01f;
            float open = g.exposed() ? 3.5f : 0;
            if (g.attack() == GyreWarden.PULSE) open = -0.6f * ramp(t, GyreWarden.PULSE_WINDUP);
            for (int i = 0; i < 6; i++) {
                plates[i].x += OUT[i][0] * open;
                plates[i].y += OUT[i][1] * open;
                plates[i].z += OUT[i][2] * open;
            }
            float pulse = 1 + 0.06f * Mth.sin(age * 0.3f);
            core.xScale = core.yScale = core.zScale = pulse;
        }
    }
}
