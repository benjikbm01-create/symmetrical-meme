package com.starhaven.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.client.hud.BuilderHud;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws the ghost of the module the Habitat Builder would place: green when it fits, red when it does not. */
public final class BuilderPreview {

    private BuilderPreview() {}

    public static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        HabitatBuilder.Plan plan = BuilderHud.plan(mc, mc.player);
        if (plan == null) return;
        PoseStack pose = context.matrixStack() != null ? context.matrixStack() : new PoseStack();
        MultiBufferSource buffers = context.consumers();
        if (buffers == null) return;
        Vec3 cam = context.camera().getPosition();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        float r = plan.valid() ? 0.35f : 0.95f, gr = plan.valid() ? 0.95f : 0.3f, b = plan.valid() ? 0.55f : 0.25f;
        AABB box = plan.box();
        DebugRenderer.renderFilledBox(pose, buffers, box.inflate(0.002), r, gr, b, 0.12f);
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, lines, box.inflate(0.004), r, gr, b, 0.9f);
        // Floor outline and the module's doors/ports, so you can see which way it faces.
        AABB floor = new AABB(box.minX, box.minY, box.minZ, box.maxX, box.minY + 1, box.maxZ);
        LevelRenderer.renderLineBox(pose, lines, floor, r, gr, b, 0.5f);
        ModuleType type = plan.type();
        for (int i = 0; i < type.ports.size(); i++) {
            BlockPos c = ModuleLayout.portCenter(type, plan.rotation(), plan.min(), i);
            AABB port = new AABB(c).inflate(1, 1, 1).deflate(type == ModuleType.AIRLOCK ? 0.9 : 0.05);
            LevelRenderer.renderLineBox(pose, lines, port, 0.3f, 0.85f, 1f, 0.9f);
        }
        if (type == ModuleType.AIRLOCK) {
            BlockPos door = ModuleLayout.toWorld(type, plan.rotation(), plan.min(), 2, 1, 4);
            LevelRenderer.renderLineBox(pose, lines, new AABB(door).expandTowards(0, 1, 0), 1f, 0.6f, 0.15f, 1f);
        }
        pose.popPose();
    }
}
