package com.starhaven.client.creature;

import com.starhaven.creature.CreatureAnim;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.Species;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * Swim animations, computed on the client from what it sees: the swim phase and speed ({@code swimPhase},
 * {@code swimAmount}, advanced from the distance moved each tick), the turning bend and the synced display value.
 * Angles are model-space radians added to the generated rest pose. {@code tools/art/generate_creatures.py} (ANIMS)
 * renders the same formulas into the preview sheets, so keep the two in step.
 */
public final class CreatureAnimations {

    private CreatureAnimations() {}

    public static float phase(Mob e, float partial) {
        CreatureAnim a = CreatureRenderer.anim(e);
        return Mth.lerp(partial, a.swimPhaseO, a.swimPhase);
    }

    public static float amount(Mob e, float partial) {
        CreatureAnim a = CreatureRenderer.anim(e);
        return Mth.lerp(partial, a.swimAmountO, a.swimAmount);
    }

    public static float bend(Mob e, float partial) {
        CreatureAnim a = CreatureRenderer.anim(e);
        return Mth.lerp(partial, a.bendO, a.bend);
    }

    public static float display(Mob e, float partial) {
        CreatureAnim a = CreatureRenderer.anim(e);
        return Mth.lerp(partial, a.glowO, a.glow);
    }

    /** How far into its rest pose (perched, curled, buried) it is: 0..1. */
    public static float rest(Mob e, float partial) {
        CreatureAnim a = CreatureRenderer.anim(e);
        return Mth.lerp(partial, a.restO, a.rest);
    }

    /** Brightness (0..1) of the bioluminescent layer this frame. */
    /** Glow formulas of species added by later content (Stage 6 star systems): species -> (entity, partial, age). */
    public interface Glow {
        float glow(Mob e, float partial, float age);
    }

    public static final java.util.Map<Species, Glow> EXTRA_GLOW = new java.util.HashMap<>();

    static float glow(Species sp, Mob e, float partial, float age) {
        Glow extra = EXTRA_GLOW.get(sp);
        if (extra != null) return extra.glow(e, partial, age);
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
        if (sp == HalcyonSpecies.MOSSBACK) return 0.55f + 0.25f * Mth.sin(age * 0.04f + id);
        if (sp == HalcyonSpecies.SPORE_CRAWLER) return 0.6f + 0.25f * Mth.sin(age * 0.06f + id) + 0.3f * rest(e, partial);
        if (sp == HalcyonSpecies.PARASOL_GLIDER) return 0.5f + 0.2f * Mth.sin(age * 0.05f + id);
        if (sp == HalcyonSpecies.GLOWMOTH) return (0.75f + 0.25f * Mth.sin(age * 0.12f + id)) * (1 - 0.7f * rest(e, partial));
        if (sp == HalcyonSpecies.REEFDART) return 0.7f + 0.3f * Mth.sin(age * 0.08f + id);
        if (sp == HalcyonSpecies.LANTERN_SLUG) return 0.7f + 0.2f * Mth.sin(age * 0.05f + id) + 0.2f * display(e, partial);
        if (sp == HalcyonSpecies.DEEPWING) return 0.6f + 0.3f * Mth.sin(age * 0.04f + id);
        if (sp == HalcyonSpecies.SEEP_CRAB) return 0.6f;
        if (sp == HalcyonSpecies.CLOUDBELL) return 0.55f + 0.45f * (0.5f + 0.5f * Mth.sin(phase(e, partial)));
        if (sp == HalcyonSpecies.SHARDWING) return 0.65f + 0.35f * Mth.sin(age * 0.15f + id);
        if (sp == HalcyonSpecies.CINDER_SKINK) return 0.65f + 0.15f * Mth.sin(age * 0.07f + id) + 0.3f * display(e, partial);
        if (sp == HalcyonSpecies.ASH_DELVER) return (0.6f + 0.2f * Mth.sin(age * 0.05f + id)) * (1 - 0.7f * rest(e, partial));
        Float elysian = ElysianCreatureAnimations.glow(sp, e, partial, age);
        if (elysian != null) return elysian;
        // Stage 6F: Obsidian species (client.obsidian.ObsidianAnimations)
        Float obsidian = com.starhaven.client.obsidian.ObsidianAnimations.glow(sp, e, partial, age);
        if (obsidian != null) return obsidian;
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
        public void animate(Mob e, float partial, float age) {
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

    // ================================================================== Halcyon (Stage 5E)

    /** Mossback: a tripod gait over three leg pairs (shins lift on the swing), body sway, grazing drops the neck. */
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

    /** Spore Crawler: a leg wave down four pairs; curling up tucks the legs under, folds the eyes back, lowers the face. */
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

    /** Parasol Glider: the membrane flexes as it glides; perched (hanging) it folds its wings around itself. */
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

    /** Glowmoth: fast flapping, hindwings lagging; at rest the wings sweep back flat over the abdomen. */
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

    /** Reefdart: the Frostglint's quick tail beat on a tall, flat body. */
    public static final class Reefdart implements CreatureModel.Animator {
        private final Frostglint same;

        public Reefdart(ModelPart root) {
            same = new Frostglint(root);
        }

        @Override
        public void animate(Mob e, float partial, float age) {
            same.animate(e, partial, age);
        }
    }

    /** Lantern Slug: a slow side-to-side body wave, swaying cerata, twitching rhinophores; grazing lowers the head. */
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

    /** Deepwing: slow wingbeats with the tips following, a gentle body rock, the whip tail trailing. */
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

    /** Seep Crab: a scuttling leg wave (lift on the swing), twitching eyes; feeding, its claws pick at the seep. */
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

    /** Cloudbell: the float pulses (rudder fins flare, the bladder squeezes), tendrils and ribbons trail. */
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

    /** Shardwing: rapid figure-eight wingbeats, hindwings lagging, the tail vanes steering. */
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

    /** Cinder Skink: a lizard's S-bend walk with diagonal leg pairs; basking, it lifts its head. */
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

    /** Ash Delver: spade forelimbs paddle as it moves, the head lifts to sniff, the feelers twitch. */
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
}
