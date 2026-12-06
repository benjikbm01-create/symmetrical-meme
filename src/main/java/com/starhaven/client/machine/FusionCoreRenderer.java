package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.infra.FusionReactor;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fusion Reactor's plasma: a glowing sheath around the core column that pulses while the reactor runs — faster
 * and brighter with its real output (the synced load step). Off (no fuel, no coolant, switched off, nothing to
 * supply) it is not drawn at all and the column shows its dark electrode. Culled beyond 48 blocks.
 */
public class FusionCoreRenderer implements BlockEntityRenderer<FusionReactor> {

    /** Additive glow (no lightmap): the sheath brightens what is behind it, in daylight and in the dark. */
    private static final RenderType GLOW = RenderType.eyes(TextureAtlas.LOCATION_BLOCKS);
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public FusionCoreRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FusionReactor be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(MachineBlock.LIT) || !state.getValue(MachineBlock.LIT)) return;
        boolean full = MultiblockMachineBlock.assembled(state);
        int load = Math.max(1, be.load());
        double t = be.getLevel().getGameTime() + partial;
        // Stage 7 accessibility: with reduced motion the plasma glows steadily instead of pulsing
        float pulse = com.starhaven.client.settings.ClientSettings.reducedMotion() ? 0.5f : (float) (0.5 + 0.5 * Math.sin(t * (0.12 + 0.035 * load)));
        float k = 0.16f + 0.03f * load + 0.2f * pulse;
        VertexConsumer vc = buffers.getBuffer(GLOW);
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.draw(p, vc, ModelDraw.model(full ? MachineModelsClient.CORE : MachineModelsClient.CORE_COMPACT),
            k, k, k, 1f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        saved.restore(p);
    }

    @Override
    public boolean shouldRenderOffScreen(FusionReactor be) {
        return true;    // the column stands on the corner the four lower cells share
    }

    @Override
    public int getViewDistance() {
        return 48;
    }
}
