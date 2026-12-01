package com.starhaven.client.creature;

import com.starhaven.creature.AquaticCreature;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Species;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * Swim animations, computed on the client from what it sees: the swim phase and speed ({@code swimPhase},
 * {@code swimAmount}, advanced from the distance moved each tick), the turning bend and the synced display value.
 * Angles are model-space radians added to the generated rest pose. {@code tools/art/generate_creatures.py} (ANIMS)
 * renders the same formulas into the preview sheets, so keep the two in step.
 */
public final class CreatureAnimations {

    private CreatureAnimations() {}

    static float phase(AquaticCreature e, float partial) {
        return Mth.lerp(partial, e.swimPhaseO, e.swimPhase);
    }

    static float amount(AquaticCreature e, float partial) {
        return Mth.lerp(partial, e.swimAmountO, e.swimAmount);
    }

    static float bend(AquaticCreature e, float partial) {
        return Mth.lerp(partial, e.bendO, e.bend);
    }

    static float display(AquaticCreature e, float partial) {
        return Mth.lerp(partial, e.glowO, e.glow);
    }

    /** Brightness (0..1) of the bioluminescent layer this frame. */
    static float glow(Species sp, AquaticCreature e, float partial, float age) {
        float id = e.getId() * 0.37f;
        if (sp == CreatureSpecies.FROSTGLINT) return 0.72f + 0.28f * Mth.sin(age * 0.08f + id);
        if (sp == CreatureSpecies.VENTSHELL) return 0.8f + 0.2f * Mth.sin(age * 0.05f + id);
        if (sp == CreatureSpecies.LANTERN_BELL) return 0.55f + 0.45f * (0.5f + 0.5f * Mth.sin(phase(e, partial)));
        if (sp == CreatureSpecies.RIBBONJAW) {
            // dim at rest; a warning makes the chevrons strobe, faster and brighter the longer the intruder stays
            float g = display(e, partial);
            if (g < 0.05f) return 0.2f;
            float strobe = Mth.sin(age * (0.5f + 0.9f * g)) > 0 ? 1 : 0.3f;
            return 0.2f + 0.8f * g * strobe;
        }
        if (sp == CreatureSpecies.VEILWHALE) return 0.55f + 0.25f * Mth.sin(age * 0.03f + id) + 0.2f * display(e, partial);
        return 1;
    }

    // ------------------------------------------------------------------ species

    /** Frostglint: a quick tail beat (tail and fin lag behind the body), fluttering pectorals. */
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
        public void animate(AquaticCreature e, float partial, float age) {
            float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial)), b = bend(e, partial);
            body.yRot += -0.08f * a * Mth.sin(p);
            tail.yRot += a * Mth.sin(p - 0.9f) + b * 0.35f;
            tailFin.yRot += 0.6f * a * Mth.sin(p - 1.8f) + b * 0.2f;
            finL.zRot += 0.3f * Mth.sin(age * 0.35f);
            finR.zRot -= 0.3f * Mth.sin(age * 0.35f);
        }
    }

    /** Ventshell: a five-pair walking wave (swing + lift), sweeping feelers, a slowly flexing tail fan. */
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
        public void animate(AquaticCreature e, float partial, float age) {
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

    /** Lantern Bell: the bell contracts and relaxes (rim flaps flare, the bell squeezes), arms and tentacles trail. */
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
        public void animate(AquaticCreature e, float partial, float age) {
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

    /** Ribbonjaw: a travelling wave down six segments to the tail vane; the jaw gapes while it warns. */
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
        public void animate(AquaticCreature e, float partial, float age) {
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

    /** Veilwhale: a slow vertical body wave into the fluke, wing-like veil fins, the feeding gape. */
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
        public void animate(AquaticCreature e, float partial, float age) {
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
}
