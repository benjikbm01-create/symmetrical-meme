package com.starhaven.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.creature.AquaticCreature;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * One generated creature mesh ({@link CreatureGeometry}) plus its animator ({@link CreatureAnimations}). Every frame the
 * parts are reset to their rest pose and the animator adds its motion. Optional "lantern" parts are drawn at full
 * brightness in the main pass (so a glowing organ inside a translucent body is sorted with it, not hidden behind it).
 */
public final class CreatureModel extends EntityModel<AquaticCreature> {

    /** Poses a model for one entity and frame. */
    public interface Animator {
        void animate(AquaticCreature entity, float partial, float age);
    }

    private final ModelPart root;
    private final Animator animator;
    private final List<List<ModelPart>> lanterns;
    private float partial;

    /** {@code lanterns}: paths (part names from the root) of parts drawn full-bright. */
    public CreatureModel(ModelPart root, Function<ModelPart, Animator> animator, List<String[]> lanterns) {
        this.root = root;
        this.animator = animator.apply(root);
        List<List<ModelPart>> chains = new ArrayList<>();
        for (String[] path : lanterns) {
            ModelPart p = root;
            List<ModelPart> chain = new ArrayList<>();
            for (String name : path) {
                p = p.getChild(name);
                chain.add(p);
            }
            chains.add(chain);
        }
        this.lanterns = chains;
    }

    @Override
    public void prepareMobModel(AquaticCreature entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.partial = partialTick;
    }

    @Override
    public void setupAnim(AquaticCreature entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        root.getAllParts().forEach(p -> {
            p.resetPose();
            p.xScale = p.yScale = p.zScale = 1;
        });
        animator.animate(entity, partial, ageInTicks);
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        if (lanterns.isEmpty()) {
            root.render(pose, buffer, light, overlay, color);
            return;
        }
        for (List<ModelPart> chain : lanterns) chain.getLast().skipDraw = true;
        root.render(pose, buffer, light, overlay, color);
        for (List<ModelPart> chain : lanterns) {
            ModelPart part = chain.getLast();
            part.skipDraw = false;
            pose.pushPose();
            root.translateAndRotate(pose);
            for (int i = 0; i < chain.size() - 1; i++) chain.get(i).translateAndRotate(pose);
            part.render(pose, buffer, LightTexture.FULL_BRIGHT, overlay, color);
            pose.popPose();
        }
    }
}
