package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.industry.EnvironmentGenerator;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Wind Turbine's rotor: a hub and three blades turning about the nacelle's axis. Its speed eases toward the
 * server's synced output step ({@link EnvironmentGenerator#spin()}): still with no wind, faster in storms, and it
 * coasts down when the wind drops (as a real rotor would). Nothing else moves; beyond 96 blocks it is not drawn.
 */
public class WindTurbineRenderer implements BlockEntityRenderer<EnvironmentGenerator> {

    /** Rotor pivot in north-facing model pixels (batch b01 notes: (8, 41, 1); compact = x 1/3 about (8, 0, 8)), full and compact. */
    private static final float PX = 8, PY = 41, PZ = 1;
    private static final float CX = 8, CY = 41 / 3f, CZ = 1 / 3f + 16 / 3f;
    private static final float THIRD = (float) (2 * Math.PI / 3);

    private final ModelDraw.Saved saved = new ModelDraw.Saved();
    private final BlockPos.MutableBlockPos lightPos = new BlockPos.MutableBlockPos();

    public WindTurbineRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(EnvironmentGenerator be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        if (be.kind() != EnvironmentGenerator.Kind.WIND || be.getLevel() == null) return;
        BlockState state = be.getBlockState();
        if (!state.hasProperty(MachineBlock.FACING)) return;
        boolean full = MultiblockMachineBlock.assembled(state);
        // integrate the angle with the frame time; the speed eases toward the synced target (about a second)
        double now = be.getLevel().getGameTime() + partial;
        double dt = be.rotorTime < 0 ? 0 : now - be.rotorTime;
        if (dt < 0 || dt > 40) dt = 0;
        be.rotorTime = now;
        float target = be.spin() * 1.6f;
        be.rotorSpeed += (target - be.rotorSpeed) * (float) Math.min(1, dt * 0.04);
        be.rotorAngle = (float) ((be.rotorAngle + be.rotorSpeed * dt) % 360);

        BakedModel hub = ModelDraw.model(full ? MachineModelsClient.ROTOR_HUB : MachineModelsClient.ROTOR_HUB_COMPACT);
        BakedModel blade = ModelDraw.model(full ? MachineModelsClient.ROTOR_BLADE : MachineModelsClient.ROTOR_BLADE_COMPACT);
        if (full) light = LevelRenderer.getLightColor(be.getLevel(), lightPos.setWithOffset(be.getBlockPos(), 0, 2, 0));
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        ModelDraw.translate(p, (full ? PX : CX) / 16f, (full ? PY : CY) / 16f, (full ? PZ : CZ) / 16f);
        ModelDraw.rotateZ(p, (float) Math.toRadians(be.rotorAngle));
        ModelDraw.translate(p, -0.5f, -0.5f, -0.5f);
        ModelDraw.draw(p, vc, hub, 1, 1, 1, 1, light, overlay);
        for (int i = 0; i < 3; i++) {
            ModelDraw.draw(p, vc, blade, 1, 1, 1, 1, light, overlay);
            ModelDraw.translate(p, 0.5f, 0.5f, 0.5f);
            ModelDraw.rotateZ(p, THIRD);
            ModelDraw.translate(p, -0.5f, -0.5f, -0.5f);
        }
        saved.restore(p);
    }

    @Override
    public boolean shouldRenderOffScreen(EnvironmentGenerator be) {
        return true;    // the rotor is two blocks above the block entity
    }

    @Override
    public int getViewDistance() {
        return 96;
    }
}
