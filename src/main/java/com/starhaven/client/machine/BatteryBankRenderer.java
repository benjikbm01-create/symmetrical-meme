package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.BatteryBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Battery Bank's charge pulses: while energy really moves through the bank (the synced
 * {@link BatteryBlockEntity#flow()}: stored energy rose or fell over the last second) a small lit pulse rides each of
 * the four copper straps — from the bus bar (z 9.75) into the cells (z 7) while charging, the other way while
 * discharging. A still bank draws nothing here (flow 0, also right after loading); the charge level itself is baked
 * (the {@code charge} state). Models: {@code ber_pulse_1..4} of batch b01, each modelled at rest on its strap at the
 * bus end. Culled beyond 32 blocks.
 */
public class BatteryBankRenderer implements BlockEntityRenderer<BatteryBlockEntity> {

    /** Strap path in north-facing model px (batch b01 notes): bus end z 9.75 (where the pulses are modelled), cells z 7. */
    private static final float BUS_Z = 9.75f, CELL_Z = 7f;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public BatteryBankRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BatteryBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        int flow = be.flow();
        BlockState state = be.getBlockState();
        if (flow == 0 || be.getLevel() == null || !state.hasProperty(MachineBlock.FACING)) return;
        double t = (be.getLevel().getGameTime() + partial) / 20.0;
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        for (int i = 0; i < MachineModelsClient.BANK_PULSE.length; i++) {
            double phase = (t * 0.9 + i * 0.27) % 1.0;
            float z = (float) (flow > 0 ? BUS_Z + (CELL_Z - BUS_Z) * phase : CELL_Z + (BUS_Z - CELL_Z) * phase);
            float dz = (z - BUS_Z) / 16f;
            ModelDraw.translate(p, 0, 0, dz);
            ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.BANK_PULSE[i]), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
            ModelDraw.translate(p, 0, 0, -dz);
        }
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
