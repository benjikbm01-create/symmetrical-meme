package com.starhaven.client.odyssey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starhaven.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.ToIntFunction;

/**
 * STUB (workstream O-sys) — replaced at the merge by O-art's generated renderer and model, which keep this constructor
 * and the {@link #STATE} hook.
 * <p>
 * Draws an Odyssey shell from its position, yaw and synced journey state as a plain placeholder hull: a long block of
 * white vessel hull with a glowing stern while it burns. Renders any {@link Entity}; the state comes from {@link #STATE},
 * which the client entrypoint sets (0 parked, 1 departing, 2 in transit, 3 arriving).
 */
public class OdysseyRenderer extends EntityRenderer<Entity> {

    /** The synced journey state of a shell (set by the client entrypoint; common code never touches this class). */
    public static ToIntFunction<Entity> STATE = e -> 0;

    private static final int WIDTH = 30, HEIGHT = 18, LENGTH = 110;

    public OdysseyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public void render(Entity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        var blocks = Minecraft.getInstance().getBlockRenderer();
        BlockState hull = ModBlocks.VESSEL_HULL.defaultBlockState();
        BlockState glow = ModBlocks.VESSEL_LIGHT.defaultBlockState();
        int state = STATE.applyAsInt(entity);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entity.getYRot()));
        // main hull
        pose.pushPose();
        pose.translate(-WIDTH / 2.0, 2, -LENGTH / 2.0);
        pose.scale(WIDTH, HEIGHT - 4, LENGTH);
        blocks.renderSingleBlock(hull, pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        // bridge tower at the bow
        pose.pushPose();
        pose.translate(-6, HEIGHT - 2, LENGTH / 2.0 - 22);
        pose.scale(12, 5, 16);
        blocks.renderSingleBlock(hull, pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        // engine block at the stern: lit while burning
        pose.pushPose();
        pose.translate(-10, 4, -LENGTH / 2.0 - 3);
        pose.scale(20, 10, 3);
        blocks.renderSingleBlock(state == 1 || state == 3 ? glow : hull, pose, buffers, 0xF000F0, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Entity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
