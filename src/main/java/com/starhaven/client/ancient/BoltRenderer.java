package com.starhaven.client.ancient;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import com.starhaven.ancient.entity.AncientBolt;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** A guardian's projectile: a full-bright sprite facing the camera (a glob or a shard). */
public final class BoltRenderer extends EntityRenderer<AncientBolt> {

    private static final ResourceLocation ACID = Starhaven.id("textures/entity/ancient/bolt_acid.png");
    private static final ResourceLocation SHARD = Starhaven.id("textures/entity/ancient/bolt_shard.png");

    public BoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public ResourceLocation getTextureLocation(AncientBolt bolt) {
        return bolt.kind() == AncientBolt.ACID ? ACID : SHARD;
    }

    @Override
    public void render(AncientBolt bolt, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 0.2f, 0);
        pose.scale(0.8f, 0.8f, 0.8f);
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.ZP.rotationDegrees((bolt.tickCount + partial) * 12f));
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(getTextureLocation(bolt)));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        vertex(vc, m, last, -0.5f, -0.5f, 0, 1);
        vertex(vc, m, last, 0.5f, -0.5f, 1, 1);
        vertex(vc, m, last, 0.5f, 0.5f, 1, 0);
        vertex(vc, m, last, -0.5f, 0.5f, 0, 0);
        pose.popPose();
        super.render(bolt, yaw, partial, pose, buffers, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, PoseStack.Pose last, float x, float y, float u, float v) {
        vc.addVertex(m, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
            .setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0, 1, 0);
    }
}
