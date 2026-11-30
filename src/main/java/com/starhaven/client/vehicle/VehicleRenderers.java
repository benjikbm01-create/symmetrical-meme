package com.starhaven.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import com.starhaven.registry.ModEntities;
import com.starhaven.vehicle.ExosuitEntity;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleUpgrade;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Renderers of the Pathfinder Rover and the Strider Exosuit (models from {@link VehicleGeometry}). */
public final class VehicleRenderers {

    public static final ModelLayerLocation ROVER = new ModelLayerLocation(Starhaven.id("rover"), "main");
    public static final ModelLayerLocation EXOSUIT = new ModelLayerLocation(Starhaven.id("exosuit"), "main");

    private VehicleRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(ROVER, VehicleGeometry::rover);
        EntityModelLayerRegistry.registerModelLayer(EXOSUIT, VehicleGeometry::exosuit);
        EntityRendererRegistry.register(ModEntities.ROVER, ctx -> new Renderer<>(ctx, ROVER, "rover", 1.4f));
        EntityRendererRegistry.register(ModEntities.EXOSUIT, ctx -> new Renderer<>(ctx, EXOSUIT, "exosuit", 0.9f));
    }

    static final class Renderer<T extends VehicleEntity> extends EntityRenderer<T> {
        private final ModelPart root;
        private final ResourceLocation texture, lights;

        Renderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, float shadow) {
            super(context);
            this.root = context.bakeLayer(layer);
            this.texture = Starhaven.id("textures/entity/" + name + ".png");
            this.lights = Starhaven.id("textures/entity/" + name + "_lights.png");
            this.shadowRadius = shadow;
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return texture;
        }

        @Override
        public void render(T entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            root.getAllParts().forEach(ModelPart::resetPose);
            if (entity instanceof RoverEntity rover) poseRover(rover, partial);
            else if (entity instanceof ExosuitEntity exo) poseExosuit(exo, partial);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, entity.yRotO, entity.getYRot())));
            pose.scale(-1.0F, -1.0F, 1.0F);
            int overlay = OverlayTexture.NO_OVERLAY;
            var cutout = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (String part : solids(entity)) root.getChild(part).render(pose, cutout, light, overlay);
            root.getChild("glass").render(pose, buffers.getBuffer(RenderType.entityTranslucentCull(texture)), light, overlay);
            // glowing displays and lamps; headlights only while switched on
            var eyes = buffers.getBuffer(RenderType.eyes(lights));
            root.getChild(entity instanceof RoverEntity ? "body" : "torso").render(pose, eyes, LightTexture.FULL_BRIGHT, overlay);
            if (entity.headlights() && entity.energy() > 0) root.getChild("lights").render(pose, eyes, LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();
            super.render(entity, yaw, partial, pose, buffers, light);
        }

        private static String[] solids(VehicleEntity e) {
            return e instanceof RoverEntity ? new String[]{"body", "steer_fl", "steer_fr", "wheel_rl", "wheel_rr", "lights"}
                : new String[]{"torso", "leg_l", "leg_r", "arm_l", "arm_r", "lights"};
        }

        private void poseRover(RoverEntity rover, float partial) {
            float roll = Mth.lerp(partial, rover.wheelRollO, rover.wheelRoll);
            float steer = -rover.clientSteer * VehicleGeometry.ROVER_MAX_STEER_DEGREES * Mth.DEG_TO_RAD;
            ModelPart fl = root.getChild("steer_fl"), fr = root.getChild("steer_fr");
            fl.yRot = steer;
            fr.yRot = steer;
            fl.getChild("wheel_fl").xRot = roll;
            fr.getChild("wheel_fr").xRot = roll;
            root.getChild("wheel_rl").xRot = roll;
            root.getChild("wheel_rr").xRot = roll;
        }

        private void poseExosuit(ExosuitEntity exo, float partial) {
            float phase = Mth.lerp(partial, exo.walkPhaseO, exo.walkPhase);
            float amount = exo.walkAmount;
            swingLeg(root.getChild("leg_l"), "knee_l", "foot_l", phase, amount);
            swingLeg(root.getChild("leg_r"), "knee_r", "foot_r", phase + Mth.PI, amount);
            ModelPart armL = root.getChild("arm_l"), armR = root.getChild("arm_r");
            armL.xRot += Mth.sin(phase + Mth.PI) * 0.25f * amount;
            armR.xRot += Mth.sin(phase) * 0.25f * amount;
            boolean drilling = exo.has(VehicleUpgrade.DRILL_ARM) && exo.getFirstPassenger() instanceof net.minecraft.world.entity.player.Player p && p.swinging;
            ModelPart bit = armR.getChild("forearm_r").getChild("drill_bit");
            bit.zRot = (exo.tickCount + partial) * (drilling ? 1.2f : 0.05f);
            if (exo.boosting()) {
                root.getChild("leg_l").xRot -= 0.3f;
                root.getChild("leg_r").xRot -= 0.3f;
            }
        }

        private static void swingLeg(ModelPart hip, String knee, String foot, float phase, float amount) {
            float s = Mth.sin(phase);
            hip.xRot += s * 0.45f * amount;
            ModelPart k = hip.getChild(knee);
            k.xRot -= Math.max(0, Mth.sin(phase + Mth.HALF_PI)) * 0.5f * amount;   // bend on the forward swing
            k.getChild(foot).xRot -= s * 0.25f * amount;                             // keep the foot flat-ish
        }
    }
}
