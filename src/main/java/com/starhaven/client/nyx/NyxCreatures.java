package com.starhaven.client.nyx;

import com.starhaven.client.creature.CreatureAnimations;
import com.starhaven.client.creature.CreatureModel;
import com.starhaven.client.creature.CreatureRenderers;
import com.starhaven.creature.Species;
import com.starhaven.nyx.NyxSpecies;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.starhaven.client.creature.CreatureAnimations.amount;
import static com.starhaven.client.creature.CreatureAnimations.display;
import static com.starhaven.client.creature.CreatureAnimations.phase;

/**
 * The Nyx wildlife on the client (Stage 6G): each species' generated mesh ({@link NyxCreatureGeometry}), its animator
 * (the formulas below; {@code tools/art/generate_creatures_nyx.py} mirrors them for the previews) and its glow.
 */
public final class NyxCreatures {

    private NyxCreatures() {}

    public static void init() {
        reg(NyxSpecies.LUMENFLY, NyxCreatureGeometry::lumenfly, Lumenfly::new, NyxCreatureGeometry.LUMENFLY_CENTER, 0.6f, 0.15f, 0.1f, false,
            List.of(), (e, p, age) -> 0.75f + 0.25f * Mth.sin(age * 0.21f + e.getId() * 0.37f));
        reg(NyxSpecies.DUSKHORN, NyxCreatureGeometry::duskhorn, Duskhorn::new, NyxCreatureGeometry.DUSKHORN_CENTER, 0f, 0.08f, 0.6f, false,
            List.of(), (e, p, age) -> 0.6f + 0.2f * Mth.sin(age * 0.05f + e.getId() * 0.37f));
        reg(NyxSpecies.GLOOMSTALKER, NyxCreatureGeometry::gloomstalker, Gloomstalker::new, NyxCreatureGeometry.GLOOMSTALKER_CENTER, 0f, 0.1f,
            0.5f, false, List.of(), (e, p, age) -> {
                // dim at rest; a warning raises the frill and strobes it, faster the longer the intruder stays
                float g = display(e, p);
                if (g < 0.05f) return 0.3f;
                float strobe = Mth.sin(age * (0.5f + 0.9f * g)) > 0 ? 1 : 0.35f;
                return 0.3f + 0.7f * g * strobe;
            });
        reg(NyxSpecies.NOCTURNE, NyxCreatureGeometry::nocturne, Nocturne::new, NyxCreatureGeometry.NOCTURNE_CENTER, 0.2f, 0.06f, 0f, true,
            List.<String[]>of(new String[]{"body", "core"}), (e, p, age) -> 0.55f + 0.45f * (0.5f + 0.5f * Mth.sin(phase(e, p))));
        reg(NyxSpecies.RIMEBACK, NyxCreatureGeometry::rimeback, Rimeback::new, NyxCreatureGeometry.RIMEBACK_CENTER, 0f, 0.08f, 0.8f, false,
            List.of(), (e, p, age) -> 0.5f + 0.2f * Mth.sin(age * 0.04f + e.getId() * 0.37f));
        reg(NyxSpecies.ICEWISP, NyxCreatureGeometry::icewisp, Icewisp::new, NyxCreatureGeometry.ICEWISP_CENTER, 0.5f, 0.15f, 0.1f, true,
            List.<String[]>of(new String[]{"body", "core"}), (e, p, age) -> 0.75f + 0.25f * Mth.sin(age * 0.15f + e.getId() * 0.37f));
        reg(NyxSpecies.VOIDSKATE, NyxCreatureGeometry::voidskate, Voidskate::new, NyxCreatureGeometry.VOIDSKATE_CENTER, 0.7f, 0.1f, 0.3f, false,
            List.of(), (e, p, age) -> 0.6f + 0.3f * Mth.sin(age * 0.06f + e.getId() * 0.37f));
    }

    private static void reg(Species sp, Supplier<LayerDefinition> mesh, Function<ModelPart, CreatureModel.Animator> animator, float center,
                            float pitchFactor, float sizeSpread, float shadow, boolean translucent, List<String[]> lanterns,
                            CreatureAnimations.Glow glow) {
        CreatureRenderers.register(new CreatureRenderers.Spec(sp, CreatureRenderers.layer(sp), animator, center, pitchFactor, sizeSpread,
            shadow, translucent, lanterns, 0, 0, 0), mesh);
        CreatureAnimations.EXTRA_GLOW.put(sp, glow);
    }

    // ------------------------------------------------------------------ animators

    /** Lumenfly: a fast wing buzz, a bobbing lantern, twitching antennae. */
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

    /** Duskhorn: a diagonal walking gait on long legs; the neck drops to graze (display). */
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

    /** Gloomstalker: a splayed tripod gait; the warning (display) raises and spreads the frill and shakes the rattle. */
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

    /** Nocturne: the bell pulses (thrust follows the pulse), the veils flare with it, the arms trail and sway. */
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

    /** Rimeback: a steady four-legged walk; the head drops to scrape for lichen (display). */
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

    /** Icewisp: fluttering fin-wings, a swaying crest and streamer. */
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

    /** Voidskate: slow undulating wingbeats (the tips lag), a whip tail. */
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
}
