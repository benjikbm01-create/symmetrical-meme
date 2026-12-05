package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.fabricator.FabricatorBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Fabricator's gantry while it works ({@link FabricatorBlock#WORKING}, a few seconds after each craft): the
 * bridge runs along the rails, the tool head sweeps across it over the print bed and its nozzle lamp glows. Idle, the
 * baked model shows the gantry parked at the back and nothing is drawn here. Culled beyond 32 blocks.
 */
public class FabricatorRenderer implements BlockEntityRenderer<FabricatorBlockEntity> {

    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public FabricatorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FabricatorBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(FabricatorBlock.WORKING) || !state.getValue(FabricatorBlock.WORKING)) return;
        double t = (be.getLevel().getGameTime() + partial) / 20.0;
        float x = (float) FabricatorBlock.headX(t), z = (float) FabricatorBlock.headZ(t);
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(FabricatorBlock.FACING));
        // bridge: its beam is at z 1..2 in its model; centre it on the head's z
        ModelDraw.translate(p, 0, 0, (z - 1.5f) / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_BRIDGE), 1, 1, 1, 1, light, overlay);
        // head: modelled around (8, _, 8)
        ModelDraw.translate(p, (x - 8) / 16f, 0, (1.5f - 8) / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_HEAD), 1, 1, 1, 1, light, overlay);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_NOZZLE), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
