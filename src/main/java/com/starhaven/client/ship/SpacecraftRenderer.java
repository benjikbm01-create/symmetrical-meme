package com.starhaven.client.ship;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starhaven.ship.SkylarkEntity;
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
 * Draws the Skylark: the box model in four passes (albedo, steady lights, strobes, thrust), all
 * additive emissive passes use {@link RenderType#eyes} so they glow at night without a lightmap. Movement during
 * departure and arrival comes from the entity position; this renderer only adds gear retraction, exhaust and a gentle
 * pitch for winged hulls.
 */
public class SpacecraftRenderer<T extends net.minecraft.world.entity.Entity> extends EntityRenderer<T> {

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
    public ResourceLocation getTextureLocation(T entity) {
        return style.texture();
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double camX, double camY, double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) return false;
        if (entity.noCulling) return true;
        AABB box = entity.getBoundingBoxForCulling().inflate(style.cullMargin());
        return frustum.isVisible(box.expandTowards(0, -1.5, 0)); // exhaust plumes hang below the feet
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        // Both shuttles and vessel shells use the same four flight states.
        int stateIndex;
        float stateTicks, descent;
        if (entity instanceof SkylarkEntity s) {
            stateIndex = s.state().ordinal();
            stateTicks = s.stateTicks();
            descent = SkylarkEntity.DESCENT_TICKS;
        } else if (entity instanceof com.starhaven.space.WayfarerEntity w) {
            stateIndex = w.state().ordinal();
            stateTicks = w.stateTicks();
            descent = com.starhaven.space.VesselRecord.DESCENT_TICKS;
        } else {
            stateIndex = 0;
            stateTicks = 0;
            descent = 1;
        }
        SkylarkEntity.State state = SkylarkEntity.State.values()[stateIndex];
        // (Stage 5: the ship is drawn while it crosses the transit lane — you ride in it, so it must be there)
        float t = stateTicks + partialTick;
        float thrust;
        float deployed;
        float pitch;
        // a shuttle's launch starts with the hold-down (7K): the engines build thrust on the clamps before it lifts
        int hold = entity instanceof SkylarkEntity ? SkylarkEntity.HOLD_TICKS : 0;
        if (state == SkylarkEntity.State.LAUNCHING) {
            thrust = hold > 0 ? 0.15f + 0.85f * ramp(t, 0, hold) : ramp(t, 0, 8);
            deployed = 1 - ramp(t, hold + 20, hold + 40);
            pitch = SkylarkEntity.flightPitch(state, t, style.flightPitch(), hold); // the pilot's seat uses the same pitch
        } else if (state == SkylarkEntity.State.TRANSIT) {
            thrust = 0.7f;          // cruising between worlds: gear up, engines lit
            deployed = 0;
            pitch = 0;
        } else if (state == SkylarkEntity.State.COUNTDOWN) {
            // the igniters glow in the last seconds of the countdown, gear down
            thrust = 0.12f * ramp(t, SkylarkEntity.COUNTDOWN_TICKS - 25, SkylarkEntity.COUNTDOWN_TICKS);
            deployed = 1;
            pitch = 0;
        } else if (state == SkylarkEntity.State.MANEUVER || state == SkylarkEntity.State.FLYING) {
            thrust = 0.35f;         // ground maneuvering: hovering on low thrust, gear out for the set-down
            deployed = 1;
            pitch = 0;
        } else if (state == SkylarkEntity.State.DESCENDING) {
            thrust = 0.45f;         // setting down: gear out
            deployed = 1;
            pitch = 0;
        } else if (state == SkylarkEntity.State.ARRIVING) {
            float end = descent;
            thrust = 1 - ramp(t, end - 6, end);
            deployed = ramp(t, end - 50, end - 20);
            pitch = 0;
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
        // Stage 7J: draw the hull centred on its footprint (the Skylark's and Condor's models sit nose-ward of the origin)
        if (entity instanceof SkylarkEntity ship && ship.shipClass().drawnOffset() != 0) {
            poseStack.translate(0, 0, ship.shipClass().drawnOffset());
        }

        int overlay = OverlayTexture.NO_OVERLAY;
        // the transit lane is unlit empty space: light the hull by the stars rather than leaving it black
        if (state == SkylarkEntity.State.TRANSIT) packedLight = net.minecraft.client.renderer.LightTexture.FULL_BRIGHT;
        model.renderToBuffer(poseStack, buffers.getBuffer(RenderType.entityCutoutNoCull(style.texture())), packedLight,
            overlay, -1);
        // Cockpit glass: translucent with back-face culling, so from inside and outside you look through one pane; no
        // depth writes, so the crew in the seats stays visible whatever order the entities are drawn in.
        model.renderGlass(poseStack, buffers.getBuffer(ShipGlassRenderType.of(style.texture())), packedLight,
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
