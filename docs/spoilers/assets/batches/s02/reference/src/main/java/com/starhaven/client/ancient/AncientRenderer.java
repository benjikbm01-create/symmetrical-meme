package com.starhaven.client.ancient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.starhaven.Starhaven;
import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.entity.Sentinel;
import com.starhaven.client.creature.CreatureModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

import java.util.List;
import java.util.function.Function;

/**
 * Draws a sentinel or a great guardian: its generated model posed by its animator, its glow layer (full-bright,
 * brighter while it winds up or lies open), and the guardians' own movements that are not part poses (sinking under
 * the floor, a slow float).
 */
public final class AncientRenderer extends MobRenderer<Mob, CreatureModel> {

    private final ResourceLocation texture, glow;
    private final String id;

    public AncientRenderer(EntityRendererProvider.Context ctx, String id, ModelLayerLocation layer, Function<ModelPart, CreatureModel.Animator> animator,
                           float shadow) {
        super(ctx, new CreatureModel(ctx.bakeLayer(layer), animator, List.of()), shadow);
        this.id = id;
        this.texture = Starhaven.id("textures/entity/ancient/" + id + ".png");
        this.glow = Starhaven.id("textures/entity/ancient/" + id + "_glow.png");
        addLayer(new Glow(this));
    }

    @Override
    public ResourceLocation getTextureLocation(Mob entity) {
        return texture;
    }

    @Override
    protected void setupRotations(Mob e, PoseStack pose, float bob, float yBodyRot, float partial, float scale) {
        super.setupRotations(e, pose, bob, yBodyRot, partial, scale);
        if (e instanceof Hollowmaw m) {
            float t = m.clientAttackTime(partial);
            float depth = 0;
            if (m.attack() == Hollowmaw.BURROW) depth = Mth.clamp(t / Hollowmaw.SINK, 0, 1) * 2.6f;
            else if (m.attack() == Hollowmaw.DAZED && t < 6) depth = (1 - t / 6f) * 2.6f;
            if (depth > 0) pose.translate(0, -depth, 0);
        } else if (e instanceof AncientGuardian g && id.equals("gyre_warden")) {
            pose.translate(0, Mth.sin((e.tickCount + partial) * 0.08f) * 0.12f, 0);
        }
    }

    @Override
    protected void scale(Mob e, PoseStack pose, float partial) {
        // the generated meshes stand on y = 0; cancel the renderer's 1.501 offset meant for vanilla-style models
        pose.translate(0, 1.501f, 0);
    }

    @Override
    protected float getFlipDegrees(Mob entity) {
        return entity instanceof Sentinel ? 90 : 0;
    }

    /** How bright the glow layer burns now. */
    private float glowLevel(Mob e, float partial, float age) {
        if (e instanceof Sentinel s) {
            return switch (s.state()) {
                case Sentinel.DORMANT -> 0.25f;
                case Sentinel.CHARGING -> Mth.sin(age * 1.4f) > 0 ? 1.0f : 0.7f;
                case Sentinel.STUNNED -> 0.15f + 0.3f * Math.abs(Mth.sin(age * 0.9f));
                default -> 0.7f;
            };
        }
        if (e instanceof AncientGuardian g) {
            float base = 0.55f + 0.1f * Mth.sin(age * 0.1f);
            if (g.attack() != 0) base += 0.25f * Mth.clamp(g.clientAttackTime(partial) / 20f, 0, 1);
            if (g.exposed()) base = 0.85f + 0.15f * Mth.sin(age * 0.6f);
            return base;
        }
        return 0.6f;
    }

    private final class Glow extends RenderLayer<Mob, CreatureModel> {
        Glow(AncientRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, Mob e, float limbSwing, float limbSwingAmount, float partial,
                           float age, float netHeadYaw, float headPitch) {
            float k = Mth.clamp(glowLevel(e, partial, age), 0, 1);
            if (e.deathTime > 0) k *= Math.max(0, 1 - (e.deathTime + partial) / 20f);
            if (k <= 0.01f || e.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glow)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                FastColor.ARGB32.colorFromFloat(1, k, k, k));
        }
    }
}
