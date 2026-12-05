package com.starhaven.client.obsidian;

import com.starhaven.client.creature.CreatureModel;
import com.starhaven.creature.Species;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.obsidian.TempestStorms;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import static com.starhaven.client.creature.CreatureAnimations.amount;
import static com.starhaven.client.creature.CreatureAnimations.display;
import static com.starhaven.client.creature.CreatureAnimations.phase;
import static com.starhaven.client.creature.CreatureAnimations.rest;

/**
 * Animators of the Obsidian species (Stage 6F), on the shared creature architecture: model-space radians added to the
 * generated rest pose, from the client animation state. {@code tools/art/creatures_obsidian.py} (ANIMS) renders the
 * same formulas into the preview sheets.
 */
public final class ObsidianAnimations {

    private ObsidianAnimations() {}

    /** Brightness of the glow layer, or null for a species that is not the Obsidian system's. */
    public static Float glow(Species sp, Mob e, float partial, float age) {
        float id = e.getId() * 0.37f;
        if (sp == ObsidianSpecies.ORE_GRAZER) return 0.6f + 0.2f * Mth.sin(age * 0.04f + id);
        if (sp == ObsidianSpecies.FERROWING) return (0.55f + 0.3f * Mth.sin(age * 0.11f + id)) * (1 - 0.5f * rest(e, partial));
        if (sp == ObsidianSpecies.STORM_SKIMMER) {
            // the veins flicker with static, brighter in a storm
            float storm = TempestStorms.intensity(e.level().getGameTime());
            float flick = Mth.sin(age * (0.3f + storm * 0.9f) + id) > 0.6f ? 1 : 0.7f;
            return Math.min(1, (0.55f + 0.35f * storm) * flick + 0.1f * Mth.sin(age * 0.05f));
        }
        if (sp == ObsidianSpecies.COIL_SNAIL) return (0.6f + 0.3f * Mth.sin(age * 0.03f + id)) * (1 - 0.4f * rest(e, partial));
        if (sp == ObsidianSpecies.SLAG_BEETLE) {
            float warn = display(e, partial);                     // Stage 7F: the seam strobes while it warns
            return 0.7f + 0.2f * Mth.sin(age * 0.06f + id) * (1 - warn) + 0.3f * warn * (Mth.sin(age * (0.4f + 0.6f * warn)) > 0 ? 1 : 0);
        }
        if (sp == ObsidianSpecies.EMBER_RAY) return 0.7f + 0.3f * Mth.sin(age * 0.05f + id);
        return null;
    }

    /** Ore Grazer: tripod gait on six stubby legs; the head drops to the lichen while it grazes. */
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

    /** Ferrowing: quick wingbeats; perched on a formation it folds its wings up over its back. */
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

    /** Storm Skimmer: a glider's slow flex of the wings and a trailing tail with its steering vane. */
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

    /** Coil Snail: eye stalks sway; hiding, it pulls head and eyes into the shell. */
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

    /** Slag Beetle: alternating tripods of spiny legs; the head turns now and then. */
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

    /** Ember Ray: slow, deep wingbeats with the tips trailing; the whip tail follows. */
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
}
