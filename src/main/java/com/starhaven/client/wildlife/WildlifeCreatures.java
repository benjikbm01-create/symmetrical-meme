package com.starhaven.client.wildlife;

import com.starhaven.client.creature.CreatureAnimations;
import com.starhaven.client.creature.CreatureModel;
import com.starhaven.client.creature.CreatureRenderers;
import com.starhaven.wildlife.WildlifeSpecies;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.List;

import static com.starhaven.client.creature.CreatureAnimations.amount;
import static com.starhaven.client.creature.CreatureAnimations.display;
import static com.starhaven.client.creature.CreatureAnimations.phase;

/**
 * The Stage 7F hunters on the client: the generated meshes ({@link WildlifeCreatureGeometry}), the animators below
 * ({@code tools/art/generate_creatures_stage7.py} mirrors them for the previews) and their glow, which flares while
 * they hunt (the synced display value is 100 during a fight).
 */
public final class WildlifeCreatures {

    private WildlifeCreatures() {}

    public static void init() {
        CreatureRenderers.register(new CreatureRenderers.Spec(WildlifeSpecies.SCORCHBACK, CreatureRenderers.layer(WildlifeSpecies.SCORCHBACK),
            Scorchback::new, WildlifeCreatureGeometry.SCORCHBACK_CENTER, 0f, 0.08f, 0.55f, false, List.of(), 0, 0, 0),
            WildlifeCreatureGeometry::scorchback);
        CreatureAnimations.EXTRA_GLOW.put(WildlifeSpecies.SCORCHBACK, (e, p, age) ->
            0.55f + 0.15f * Mth.sin(age * 0.09f + e.getId()) + 0.3f * display(e, p));
        CreatureRenderers.register(new CreatureRenderers.Spec(WildlifeSpecies.RIFTCRAWLER, CreatureRenderers.layer(WildlifeSpecies.RIFTCRAWLER),
            Riftcrawler::new, WildlifeCreatureGeometry.RIFTCRAWLER_CENTER, 0f, 0.08f, 0.5f, false, List.of(), 0, 0, 0),
            WildlifeCreatureGeometry::riftcrawler);
        CreatureAnimations.EXTRA_GLOW.put(WildlifeSpecies.RIFTCRAWLER, (e, p, age) ->
            0.35f + 0.1f * Mth.sin(age * 0.05f + e.getId()) + 0.55f * display(e, p));
    }

    /** Scorchback: a tripod gait; hunting raises the crest, drops the jaw on the glowing maw and lowers the head. */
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

    /** Riftcrawler: long legs swing and lift; to strike it raises its forelimbs and opens the blades. */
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
}
