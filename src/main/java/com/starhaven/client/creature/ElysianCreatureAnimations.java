package com.starhaven.client.creature;

import com.starhaven.creature.Species;
import com.starhaven.elysian.ElysianCreatures;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import static com.starhaven.client.creature.CreatureAnimations.amount;
import static com.starhaven.client.creature.CreatureAnimations.display;
import static com.starhaven.client.creature.CreatureAnimations.phase;
import static com.starhaven.client.creature.CreatureAnimations.rest;

/**
 * Animations of the Elysian species (Stage 6E), on the shared animation state ({@link CreatureAnimations}: swim/walk
 * phase and amount, display value, rest). Model-space radians added to the generated rest pose
 * ({@link ElysianCreatureGeometry}); {@code tools/art/generate_creatures_elysian.py} (ANIMS) renders the same formulas
 * into the preview sheets, so keep the two in step.
 */
public final class ElysianCreatureAnimations {

    private ElysianCreatureAnimations() {}

    private static ModelPart at(ModelPart root, String... path) {
        ModelPart p = root;
        for (String s : path) p = p.getChild(s);
        return p;
    }

    /** Brightness (0..1) of the glow layer, or null for species that are not Elysian. */
    static Float glow(Species sp, Mob e, float partial, float age) {
        float id = e.getId() * 0.37f;
        if (sp == ElysianCreatures.WINDRAY) return 0.55f + 0.3f * Mth.sin(age * 0.03f + id);
        if (sp == ElysianCreatures.PUFFKIN) return 0.6f + 0.4f * (0.5f + 0.5f * Mth.sin(phase(e, partial)));
        if (sp == ElysianCreatures.PLUMEHORN) return 0.5f;
        if (sp == ElysianCreatures.SHIMMERHORN) return 0.6f + 0.35f * Mth.sin(age * 0.025f + id);
        if (sp == ElysianCreatures.GLIMMERKIT) return 0.75f + 0.25f * Mth.sin(age * 0.09f + id);
        if (sp == ElysianCreatures.NIGHTWISP) return (0.7f + 0.3f * Mth.sin(age * 0.07f + id)) * (1 - 0.6f * rest(e, partial));
        if (sp == ElysianCreatures.THORNMAW) {
            // the quill tips smoulder at rest; a warning makes them strobe, faster the longer the intruder stays
            float g = display(e, partial);
            if (g < 0.05f) return 0.25f;
            float strobe = Mth.sin(age * (0.45f + 0.8f * g)) > 0 ? 1 : 0.35f;
            return 0.25f + 0.75f * g * strobe;
        }
        if (sp == ElysianCreatures.PEARLBACK) return 0.5f;
        if (sp == ElysianCreatures.SUNSKIPPER) return 0.7f + 0.3f * Mth.sin(age * 0.1f + id);
        if (sp == ElysianCreatures.SHORE_STRIDER) return 0.6f;
        return null;
    }

    /** Windray: slow, deep wingbeats rippling out to the tips; the whip tail and head lobes trail. */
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

    /** Puffkin: the sac swells and eases with each pulse; feelers fan to steer, the crest flicks. */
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

    /** Diagonal-pair walk for four legs (front-left with hind-right). */
    static void walk(ModelPart fl, ModelPart fr, ModelPart hl, ModelPart hr, float p, float amp) {
        fl.xRot += amp * Mth.sin(p);
        hr.xRot += amp * Mth.sin(p);
        fr.xRot += amp * Mth.sin(p + Mth.PI);
        hl.xRot += amp * Mth.sin(p + Mth.PI);
    }

    /** Plumehorn: a brisk diagonal gait; grazing drops the neck; ears flick, the tail plume twitches. */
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

    /** Shimmerhorn: a long-legged stride (shins fold on the swing); grazing lowers the long neck; antlers sway. */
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

    /** Glimmerkit: a quick scamper; the tail curls and wags, ears flick, the head tilts as it looks at you. */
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

    /** Nightwisp: the veils flex as it glides; roosting (hanging by day) it folds them around itself. */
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

    /** Thornmaw: a low prowl; warning, it raises its head, gapes and rattles its quills (the whole crest shivers). */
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

    /** Pearlback: long strokes of the front flippers (a turtle's flight), the rear ones steering; the head looks about. */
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

    /** Sunskipper: a quick tail beat; the wing-fins flutter. */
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

    /** Shore Strider: a stilted stride (shins fold on the swing), the neck bobbing with each step; feeding, it probes. */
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
}
