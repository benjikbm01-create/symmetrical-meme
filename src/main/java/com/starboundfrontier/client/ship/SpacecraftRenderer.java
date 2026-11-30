package com.starboundfrontier.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starboundfrontier.ship.SpacecraftEntity;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/**
 * Draws a crewed spacecraft exterior: the box model in four passes (albedo, steady lights, strobes, thrust), all
 * additive emissive passes use {@link RenderType#eyes} so they glow at night without a lightmap. Movement during
 * departure and arrival comes from the entity position; this renderer only adds gear retraction, exhaust and a gentle
 * pitch for winged hulls.
 */
public class SpacecraftRenderer extends EntityRenderer<SpacecraftEntity> {

    private static final int STROBE_PERIOD = 32;

    private final SpacecraftModel model;
    private final ShipStyle style;

    public SpacecraftRenderer(EntityRendererProvider.Context context, ShipStyle style) {
        super(context);
        this.style = style;
        this.model = new SpacecraftModel(context.bakeLayer(style.layer()));
        this.shadowRadius = style.shadowRadius();
        this.shadowStrength = 0.9F;
    }

    @Override
    public ResourceLocation getTextureLocation(SpacecraftEntity entity) {
        return style.texture();
    }

    @Override
    public boolean shouldRender(SpacecraftEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) return false;
        if (entity.noCulling) return true;
        AABB box = entity.getBoundingBoxForCulling().inflate(style.cullMargin());
        return frustum.isVisible(box.expandTowards(0, -1.5, 0)); // exhaust plumes hang below the feet
    }

    @Override
    public void render(SpacecraftEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        int phase = entity.phase();
        float t = entity.phaseTicks() + partialTick;
        float end = SpacecraftEntity.ANIMATION_TICKS;
        float thrust;
        float deployed;
        float pitch;
        if (phase == SpacecraftEntity.PHASE_DEPARTING) {
            thrust = ramp(t, 0, 8);
            deployed = 1 - ramp(t, 12, 28);
            pitch = style.flightPitch() * ramp(t, 20, 60);
        } else if (phase == SpacecraftEntity.PHASE_ARRIVING) {
            thrust = 1 - ramp(t, end - 6, end);
            deployed = ramp(t, end - 36, end - 12);
            pitch = style.flightPitch() * (1 - ramp(t, 0, end - 20));
        } else {
            thrust = 0;
            deployed = 1;
            pitch = 0;
        }

        float time = entity.tickCount + partialTick + entity.getId() * 7.0F;
        float flicker = 0.9F + 0.08F * Mth.sin(time * 1.9F) + 0.05F * Mth.sin(time * 5.3F + 1.0F);
        model.pose((1 - deployed) * style.gearRetraction(), thrust * flicker);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        if (pitch != 0) {
            poseStack.translate(0, -style.pitchPivot(), 0);
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch)); // nose (-z) up
            poseStack.translate(0, style.pitchPivot(), 0);
        }

        int overlay = OverlayTexture.NO_OVERLAY;
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(style.texture())), packedLight,
            overlay, -1);

        // Steady lights: full strength at night, softer in daylight so lit glass does not look washed out.
        float daylight = entity.level() instanceof ClientLevel level ? level.getSkyDarken(partialTick) : 0.2F;
        float lights = Mth.clamp(1.3F - daylight, 0.45F, 1.0F);
        model.renderHull(poseStack, buffers.getBuffer(RenderType.eyes(style.lights())), LightTexture.FULL_BRIGHT,
            overlay, grey(lights));

        // Anti-collision strobe: a double flash every STROBE_PERIOD ticks.
        float cycle = time % STROBE_PERIOD;
        if (cycle < 2.0F || (cycle >= 5.0F && cycle < 7.0F)) {
            model.renderHull(poseStack, buffers.getBuffer(RenderType.eyes(style.strobe())), LightTexture.FULL_BRIGHT,
                overlay, -1);
        }

        if (thrust > 0.01F) {
            int glow = grey(Mth.clamp(thrust * flicker, 0, 1));
            var buffer = buffers.getBuffer(RenderType.eyes(style.thrust()));
            model.renderHull(poseStack, buffer, LightTexture.FULL_BRIGHT, overlay, glow);
            model.renderPlume(poseStack, buffer, LightTexture.FULL_BRIGHT, overlay, glow);
        }
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static float ramp(float t, float from, float to) {
        return Mth.clamp((t - from) / (to - from), 0.0F, 1.0F);
    }

    private static int grey(float brightness) {
        int v = Mth.clamp(Math.round(brightness * 255.0F), 0, 255);
        return 0xFF000000 | v << 16 | v << 8 | v;
    }
}
