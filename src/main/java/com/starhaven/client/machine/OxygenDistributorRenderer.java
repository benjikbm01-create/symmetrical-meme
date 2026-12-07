package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.oxygen.OxygenDistributorBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Oxygen Distributor's impeller behind the front grille, driven only by the synced {@code lit} state (the server
 * lights it while it supplies a habitat: filling or holding the air steady): it spins up over about a second (18°/tick,
 * the artist's {@code fan} clip: one turn a second) and coasts down over about two when it stops; idle it stands still.
 * The status strip and valve indicator are baked ({@code lit}/{@code unlit}). Model: batch b03 {@code ber_fan}, modelled
 * in place at rest about its pivot (8, 8, 1.5), turning about z. Culled beyond 32 blocks.
 */
public class OxygenDistributorRenderer implements BlockEntityRenderer<OxygenDistributorBlockEntity> {

    /** Fan pivot, north-facing model px (the {@code fan} group's origin in the delivered model; notes.md). */
    private static final float FX = 8f, FY = 8f, FZ = 1.5f;
    /** Degrees per tick at full speed (the delivered clip: 360° per 20 ticks). */
    private static final float SPEED = 18f;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public OxygenDistributorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(OxygenDistributorBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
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
        ModelDraw.rotateZ(p, (float) Math.toRadians(be.fanAngle));
        ModelDraw.translate(p, -FX / 16f, -FY / 16f, -FZ / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.DISTRIBUTOR_FAN), 1, 1, 1, 1, light, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
