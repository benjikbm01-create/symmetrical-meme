package com.starhaven.client.creature;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import com.starhaven.creature.AquaticCreature;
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

/**
 * Draws a creature: its generated model posed by its animator, the body pitched around its middle as it climbs and
 * dives, a little size variety per individual (from its UUID), and the bioluminescent layer (RenderType.eyes, so it
 * glows in the dark) whose brightness each species drives from its state ({@link CreatureAnimations#glow}).
 */
public final class CreatureRenderer extends MobRenderer<AquaticCreature, CreatureModel> {

    private final CreatureRenderers.Spec spec;
    private final ResourceLocation texture, glowTexture;

    public CreatureRenderer(EntityRendererProvider.Context context, CreatureRenderers.Spec spec) {
        super(context, new CreatureModel(context.bakeLayer(spec.layer()), spec.animator(), spec.lanterns()), spec.shadow());
        this.spec = spec;
        this.texture = Starhaven.id("textures/entity/creature/" + spec.species().id() + ".png");
        this.glowTexture = Starhaven.id("textures/entity/creature/" + spec.species().id() + "_glow.png");
        addLayer(new GlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(AquaticCreature entity) {
        return texture;
    }

    @Override
    protected RenderType getRenderType(AquaticCreature entity, boolean bodyVisible, boolean translucent, boolean glowing) {
        if (spec.translucent() && bodyVisible) return RenderType.entityTranslucent(texture);
        return super.getRenderType(entity, bodyVisible, translucent, glowing);
    }

    @Override
    protected void setupRotations(AquaticCreature e, PoseStack pose, float bob, float yBodyRot, float partial, float scale) {
        super.setupRotations(e, pose, bob, yBodyRot, partial, scale);
        float pitch = Mth.lerp(partial, e.pitchO, e.pitch) * spec.pitchFactor();
        if (pitch != 0) {
            float c = spec.center() * scale * size(e);
            pose.translate(0, c, 0);
            pose.mulPose(Axis.XP.rotationDegrees(-pitch));
            pose.translate(0, -c, 0);
        }
    }

    @Override
    protected void scale(AquaticCreature e, PoseStack pose, float partial) {
        float s = size(e);
        pose.scale(s, s, s);
        // the generated meshes stand on y = 0; cancel the renderer's 1.501 offset meant for vanilla-style models
        pose.translate(0, 1.501f, 0);
    }

    /** Individual size: ±spread around 1, fixed per animal. */
    private float size(AquaticCreature e) {
        long bits = e.getUUID().getLeastSignificantBits();
        return 1 + spec.sizeSpread() * (((bits & 0xFF) / 255f) * 2 - 1);
    }

    @Override
    protected float getFlipDegrees(AquaticCreature entity) {
        return spec.species().width() > 2 ? 0 : 90;     // small ones roll belly-up when they die; the giant sinks level
    }

    private final class GlowLayer extends RenderLayer<AquaticCreature, CreatureModel> {
        GlowLayer(CreatureRenderer parent) {
            super(parent);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AquaticCreature e, float limbSwing, float limbSwingAmount,
                           float partial, float age, float netHeadYaw, float headPitch) {
            float k = CreatureAnimations.glow(spec.species(), e, partial, age);
            if (e.deathTime > 0) k *= Math.max(0, 1 - (e.deathTime + partial) / 20f);
            if (k <= 0.01f || e.isInvisible()) return;
            int color = FastColor.ARGB32.colorFromFloat(1, k, k, k);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glowTexture)), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, color);
        }
    }
}
