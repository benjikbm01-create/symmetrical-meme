package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Oxygen Generator's moving parts, driven only by its synced {@code lit} state (the server sets it while the cell
 * really splits water: power, water, room in the buffer): the compressor fan behind its guard spins up while running
 * and coasts down when it stops, and three gas bubbles travel along the glass sight tube from the cell to the
 * receiver. The fan is always drawn (it is not in the baked model; idle it stands still); the bubbles only while
 * running. The electrolysis bubbles in the cell are an animated texture (baked). Models: batch b01 {@code ber_fan},
 * {@code ber_gas_1..3}, modelled in place at rest. Culled beyond 32 blocks.
 */
public class OxygenGeneratorRenderer implements BlockEntityRenderer<OxygenGeneratorBlockEntity> {

    /** Fan pivot and the sight tube's path, north-facing model px (batch b01 notes); the bubbles are modelled at x 6. */
    private static final float FX = 12.5f, FY = 5.5f, FZ = 2.5f;
    private static final float GAS_X0 = 6f, GAS_X1 = 8.5f;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public OxygenGeneratorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(OxygenGeneratorBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(MachineBlock.LIT) || !state.hasProperty(MachineBlock.FACING)) return;
        boolean lit = state.getValue(MachineBlock.LIT);
        double now = be.getLevel().getGameTime() + partial;
        double dt = be.fanTime < 0 ? 0 : now - be.fanTime;
        if (dt < 0 || dt > 40) dt = 0;
        be.fanTime = now;
        boolean still = com.starhaven.client.settings.ClientSettings.reducedMotion();
        be.fanSpeed += ((lit ? 24f : 0f) - be.fanSpeed) * (float) Math.min(1, dt * (lit ? 0.05 : 0.025));
        be.fanAngle = (float) ((be.fanAngle + be.fanSpeed * dt) % 360);

        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.translate(p, FX / 16f, FY / 16f, FZ / 16f);
        ModelDraw.rotateZ(p, (float) Math.toRadians(be.fanAngle));
        ModelDraw.translate(p, -FX / 16f, -FY / 16f, -FZ / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.OXY_FAN), 1, 1, 1, 1, light, overlay);
        saved.restore(p);
        if (!lit) return;
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        double t = now / 20.0;
        for (int i = 0; i < MachineModelsClient.OXY_GAS.length; i++) {
            double ph = still ? (i + 0.5) / 3.0 : (t * 1.4 + i / 3.0) % 1.0;
            float dx = (float) ((GAS_X1 - GAS_X0) * ph) / 16f;
            float dy = still ? 0 : (float) (0.2 * Math.sin((t * 3 + i) * Math.PI)) / 16f;
            ModelDraw.translate(p, dx, dy, 0);
            ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.OXY_GAS[i]), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
            ModelDraw.translate(p, -dx, -dy, 0);
        }
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
