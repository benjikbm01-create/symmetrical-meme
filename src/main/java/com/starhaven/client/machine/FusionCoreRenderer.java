package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.infra.FusionReactor;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fusion Reactor's moving parts. The plasma: a glowing sheath around the core column that pulses while the reactor
 * runs — faster and brighter with its real output (the synced load step); off (no fuel, no coolant, switched off,
 * nothing to supply) it is not drawn and the column shows its dark electrode. Batch b01: two confinement rings around
 * the vessel turn about the column while it runs, faster with the load, counter-rotating, and coast to a stop when it
 * shuts down; their field markers (the rings' emissive quads) are drawn, glowing, only while it runs. The rings are
 * not in the baked model, so they are drawn (still) when the reactor is off too. Culled beyond 48 blocks.
 */
public class FusionCoreRenderer implements BlockEntityRenderer<FusionReactor> {

    /** Additive glow (no lightmap): the sheath brightens what is behind it, in daylight and in the dark. */
    private static final RenderType GLOW = RenderType.eyes(TextureAtlas.LOCATION_BLOCKS);
    /** Ring pivots (x = z = 16, the column axis) in model px of the whole 2 x 2 x 2 machine (batch b01 notes). */
    private static final float[] RING_Y = {16.5f, 23f};
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public FusionCoreRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FusionReactor be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(MachineBlock.LIT) || !state.hasProperty(MachineBlock.FACING)) return;
        boolean lit = state.getValue(MachineBlock.LIT);
        boolean full = MultiblockMachineBlock.assembled(state);
        int load = Math.max(1, be.load());
        double t = be.getLevel().getGameTime() + partial;
        // rings: the speed (degrees per tick) eases toward the target, coasting down when the reactor stops
        double dt = be.ringTime < 0 ? 0 : t - be.ringTime;
        if (dt < 0 || dt > 40) dt = 0;
        be.ringTime = t;
        float target = lit ? 1.2f + 0.45f * load : 0f;
        be.ringSpeed += (target - be.ringSpeed) * (float) Math.min(1, dt * (lit ? 0.03 : 0.012));
        be.ringAngle = (float) ((be.ringAngle + be.ringSpeed * dt) % 360);
        PoseStack.Pose p = stack.last();
        float k = full ? 1f : 0.5f;    // the compact form is the whole machine at half size, anchored at (8, 0, 8)
        float cx = full ? 16 : 8, cz = full ? 16 : 8;
        VertexConsumer cut = buffers.getBuffer(Sheets.cutoutBlockSheet());
        for (int i = 0; i < RING_Y.length; i++) {
            var ring = ModelDraw.model(i == 0 ? (full ? MachineModelsClient.RING_LOWER : MachineModelsClient.RING_LOWER_COMPACT)
                : (full ? MachineModelsClient.RING_UPPER : MachineModelsClient.RING_UPPER_COMPACT));
            float px = cx / 16f, py = RING_Y[i] * k / 16f, pz = cz / 16f;
            saved.save(p);
            ModelDraw.face(p, state.getValue(MachineBlock.FACING));
            ModelDraw.translate(p, px, py, pz);
            ModelDraw.rotateY(p, (float) Math.toRadians(i == 0 ? be.ringAngle : -1.35f * be.ringAngle));
            ModelDraw.translate(p, -px, -py, -pz);
            ModelDraw.draw(p, cut, ring, 1, 1, 1, 1, light, overlay, lit ? LightTexture.FULL_BRIGHT : ModelDraw.SKIP_GLOW);
            saved.restore(p);
        }
        if (!lit) return;
        float pulse = com.starhaven.client.settings.ClientSettings.reducedMotion() ? 0.5f : (float) (0.5 + 0.5 * Math.sin(t * (0.12 + 0.035 * load)));
        float g = 0.16f + 0.03f * load + 0.2f * pulse;
        VertexConsumer vc = buffers.getBuffer(GLOW);
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.draw(p, vc, ModelDraw.model(full ? MachineModelsClient.CORE : MachineModelsClient.CORE_COMPACT),
            g, g, g, 1f, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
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
