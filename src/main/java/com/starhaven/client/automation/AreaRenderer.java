package com.starhaven.client.automation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.automation.CropHarvesterBlockEntity;
import com.starhaven.automation.ExcavatorBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/**
 * The visible work area of the Crop Harvester and the Excavator (Stage 7G): an outline in the world while "Show area" is
 * on. The Excavator's outline runs from its own height down to the layer it is digging, with a second, brighter
 * outline round that layer, so you see exactly where it will dig before you start it.
 */
public class AreaRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {

    public AreaRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(T be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockPos pos = be.getBlockPos();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        if (be instanceof ExcavatorBlockEntity ex) {
            if (!ex.preview()) return;
            int[] a = ExcavatorBlockEntity.area(pos, be.getBlockState(), ex.size());
            int top = pos.getY() + 1, layer = ex.layer();
            AABB all = new AABB(a[0], layer, a[1], a[2] + 1, top, a[3] + 1).move(-pos.getX(), -pos.getY(), -pos.getZ());
            LevelRenderer.renderLineBox(stack, lines, all.inflate(0.002), 0.95f, 0.57f, 0.18f, 0.9f);
            AABB cur = new AABB(a[0], layer, a[1], a[2] + 1, layer + 1, a[3] + 1).move(-pos.getX(), -pos.getY(), -pos.getZ());
            LevelRenderer.renderLineBox(stack, lines, cur.inflate(0.02), 1f, 0.85f, 0.4f, 1f);
        } else if (be instanceof CropHarvesterBlockEntity h) {
            if (!h.preview()) return;
            BlockPos c = CropHarvesterBlockEntity.fieldCentre(pos, be.getBlockState());
            int r = CropHarvesterBlockEntity.RADIUS;
            AABB field = new AABB(c.getX() - r, c.getY() - 1, c.getZ() - r, c.getX() + r + 1, c.getY() + 2, c.getZ() + r + 1)
                .move(-pos.getX(), -pos.getY(), -pos.getZ());
            LevelRenderer.renderLineBox(stack, lines, field.inflate(0.002), 0.42f, 0.84f, 0.42f, 0.9f);
        }
    }

    @Override
    public boolean shouldRenderOffScreen(T be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
