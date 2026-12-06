package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.FuelCellBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fuel Cell Generator's exhaust fan under the louvred cap of its vent stack, driven only by the synced {@code lit}
 * state (the server sets it while a canister really burns): it spins up over about a second while burning (18°/tick,
 * the artist's {@code exhaust_fan} clip: one turn a second) and coasts down over about two when it stops. It is always
 * drawn (not in the baked model; idle it stands still). The cell-stack glow, display and lamp are baked
 * ({@code lit}/{@code unlit}). Model: batch b02 {@code ber_fan}, modelled in place at rest about its pivot
 * (8, 15, 8). Culled beyond 32 blocks.
 */
public class FuelCellRenderer implements BlockEntityRenderer<FuelCellBlockEntity> {

    /** Fan pivot, north-facing model px (the {@code fan} group's origin in the delivered model). */
    private static final float FX = 8f, FY = 15f, FZ = 8f;
    /** Degrees per tick at full speed (the delivered clip: 360° per 20 ticks). */
    private static final float SPEED = 18f;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public FuelCellRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FuelCellBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(MachineBlock.LIT) || !state.hasProperty(MachineBlock.FACING)) return;
        boolean lit = state.getValue(MachineBlock.LIT);
        double now = be.getLevel().getGameTime() + partial;
        double dt = be.fanTime < 0 ? 0 : now - be.fanTime;
        if (dt < 0 || dt > 40) dt = 0;
        be.fanTime = now;
        // ease in ~1 s, coast down ~2 s (time constants 20 and 40 ticks)
        be.fanSpeed += ((lit ? SPEED : 0f) - be.fanSpeed) * (float) Math.min(1, dt * (lit ? 0.05 : 0.025));
        if (be.fanSpeed < 0.01f) be.fanSpeed = 0;
        be.fanAngle = (float) ((be.fanAngle + be.fanSpeed * dt) % 360);

        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.translate(p, FX / 16f, FY / 16f, FZ / 16f);
        ModelDraw.rotateY(p, (float) Math.toRadians(-be.fanAngle));
        ModelDraw.translate(p, -FX / 16f, -FY / 16f, -FZ / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.FUEL_CELL_FAN), 1, 1, 1, 1, light, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
