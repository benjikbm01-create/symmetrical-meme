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
    public static final ModelLayerLocation SUBMARINE = new ModelLayerLocation(Starhaven.id("submarine"), "main");

    private VehicleRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(ROVER, VehicleGeometry::rover);
        EntityModelLayerRegistry.registerModelLayer(EXOSUIT, VehicleGeometry::exosuit);
        EntityRendererRegistry.register(ModEntities.ROVER, ctx -> new Renderer<>(ctx, ROVER, "rover", 1.4f));
        EntityRendererRegistry.register(ModEntities.EXOSUIT, ctx -> new Renderer<>(ctx, EXOSUIT, "exosuit", 0.9f));
        EntityModelLayerRegistry.registerModelLayer(SUBMARINE, VehicleGeometry::submarine);
        EntityRendererRegistry.register(ModEntities.SUBMERSIBLE, ctx -> new Renderer<>(ctx, SUBMARINE, "submarine", 1.2f));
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
            else if (entity instanceof com.starhaven.vehicle.SubmersibleEntity sub) {
                float spin = Mth.lerp(partial, sub.propellerO, sub.propeller);
                root.getChild("propeller_left").zRot += spin;
                root.getChild("propeller_right").zRot -= spin;
            }
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180.0F - Mth.rotLerp(partial, entity.yRotO, entity.getYRot())));
            if (entity instanceof RoverEntity rover) {
                // suspension: the body follows the ground under its wheels and bobs on rough ground
                pose.translate(0, Mth.lerp(partial, rover.bobO, rover.bob), 0);
                pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, rover.bodyPitchO, rover.bodyPitch)));
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, rover.bodyRollO, rover.bodyRoll)));
            } else if (entity instanceof ExosuitEntity exo) {
                // the torso rises and sways a little with each step
                float phase = Mth.lerp(partial, exo.walkPhaseO, exo.walkPhase);
                pose.translate(0, Math.abs(Mth.sin(phase)) * 0.07f * exo.walkAmount, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(phase) * 2.5f * exo.walkAmount));
            }
            if (entity.headlights() && entity.energy() > 0) beams(entity, pose, buffers);
            pose.scale(-1.0F, -1.0F, 1.0F);
            int overlay = OverlayTexture.NO_OVERLAY;
            var cutout = buffers.getBuffer(RenderType.entityCutoutNoCull(texture));
            for (String part : solids(entity)) root.getChild(part).render(pose, cutout, light, overlay);
            root.getChild("glass").render(pose, buffers.getBuffer(com.starhaven.client.ship.ShipGlassRenderType.of(texture)), light, overlay);
            // glowing displays and lamps; headlights only while switched on
            var eyes = buffers.getBuffer(RenderType.eyes(lights));
            root.getChild(entity instanceof ExosuitEntity ? "torso" : "body").render(pose, eyes, LightTexture.FULL_BRIGHT, overlay);
            if (entity.headlights() && entity.energy() > 0) root.getChild("lights").render(pose, eyes, LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();
            super.render(entity, yaw, partial, pose, buffers, light);
        }

        /**
         * Soft headlight beams: additive cones from the lamps forward (local -z), widening and fading over 10 blocks.
         * Lamp positions match the models (rover headlights at the front bumper, exosuit shoulder lamps).
         */
        private static void beams(VehicleEntity e, PoseStack pose, MultiBufferSource buffers) {
            boolean rover = e instanceof RoverEntity, sub = e instanceof com.starhaven.vehicle.SubmersibleEntity;
            float y = sub ? 0.375f : rover ? 0.78f : 1.84f, z = sub ? -2.375f : rover ? -2.2f : -0.85f, xOff = sub ? 0.4375f : rover ? 0.44f : 0.75f;
            var buf = buffers.getBuffer(RenderType.lightning());
            var m = pose.last().pose();
            int seg = 10;
            float len = 10, r0 = 0.12f, r1 = 2.4f, droop = -1.2f;
            for (int side = -1; side <= 1; side += 2) {
                float x = side * xOff;
                for (int k = 0; k < seg; k++) {
                    float a0 = Mth.TWO_PI * k / seg, a1 = Mth.TWO_PI * (k + 1) / seg;
                    float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
                    buf.addVertex(m, x + c0 * r0, y + s0 * r0, z).setColor(1f, 0.95f, 0.82f, 0.16f);
                    buf.addVertex(m, x + c0 * r1, y + droop + s0 * r1, z - len).setColor(1f, 0.95f, 0.82f, 0f);
                    buf.addVertex(m, x + c1 * r1, y + droop + s1 * r1, z - len).setColor(1f, 0.95f, 0.82f, 0f);
                    buf.addVertex(m, x + c1 * r0, y + s1 * r0, z).setColor(1f, 0.95f, 0.82f, 0.16f);
                }
            }
        }

        private static String[] solids(VehicleEntity e) {
            if (e instanceof com.starhaven.vehicle.SubmersibleEntity) return new String[]{"body", "propeller_left", "propeller_right", "lights"};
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
