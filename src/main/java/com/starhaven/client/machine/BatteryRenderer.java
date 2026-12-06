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
 * The Battery's flow pulse: while energy really moves through the battery (the synced {@link BatteryBlockEntity#flow()}:
 * stored energy rose or fell over the last second, Stage 7J) a small lit pulse runs along the copper bus strap on top
 * between the two terminals — west to east while charging, east to west while discharging, 0.9 runs a second (the
 * artist's {@code flow_pulse} clip: 4.5 px along x in 1.11 s). A still battery draws nothing here (flow 0, also right
 * after loading); the charge gauge itself is baked (the {@code charge} state). With reduced motion the pulse stands in
 * the middle of the strap. Model: batch b02 {@code ber_pulse}, modelled at rest at the west end (x 5.375..6.125).
 * Culled beyond 32 blocks.
 */
public class BatteryRenderer implements BlockEntityRenderer<BatteryBlockEntity> {

    /** Travel along the strap in north-facing model px (the delivered clip's 4.5 px). */
    private static final float TRAVEL = 4.5f, RUNS_PER_SECOND = 0.9f;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public BatteryRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(BatteryBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        int flow = be.flow();
        BlockState state = be.getBlockState();
        if (flow == 0 || be.getLevel() == null || !state.hasProperty(MachineBlock.FACING)) return;
        double phase = com.starhaven.client.settings.ClientSettings.reducedMotion() ? 0.5
            : ((be.getLevel().getGameTime() + partial) / 20.0 * RUNS_PER_SECOND) % 1.0;
        float dx = (float) (TRAVEL * (flow > 0 ? phase : 1 - phase)) / 16f;
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.translate(p, dx, 0, 0);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.BATTERY_PULSE), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
