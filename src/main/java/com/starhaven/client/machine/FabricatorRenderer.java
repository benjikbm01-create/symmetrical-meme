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
 * bridge runs along the rails, the tool head sweeps across it over the print bed, its nozzle lamp glows, and the part
 * grows on the bed one 0.25 px layer per second of work (at most three). Idle, the baked {@code idle} model shows the
 * gantry parked at the back over an empty bed and nothing is drawn here. Models: batch b01 {@code ber_bridge},
 * {@code ber_head}, {@code ber_nozzle} (modelled parked at z 11.5, head at x 8) and {@code ber_layer} (on the bed at
 * y 8). Culled beyond 32 blocks.
 */
public class FabricatorRenderer implements BlockEntityRenderer<FabricatorBlockEntity> {

    /** Where the gantry parts are modelled (north-facing px): the head's x, the bridge's z. */
    private static final float REST_X = 8f, REST_Z = 11.5f;
    private static final float LAYER = 0.25f;
    private static final int MAX_LAYERS = 3;
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public FabricatorRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(FabricatorBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(FabricatorBlock.WORKING) || !state.getValue(FabricatorBlock.WORKING)) {
            be.printStart = -1;
            return;
        }
        long gt = be.getLevel().getGameTime();
        if (be.printStart < 0 || be.printStart > gt) be.printStart = gt;
        double t = (gt + partial) / 20.0;
        float dx = ((float) FabricatorBlock.headX(t) - REST_X) / 16f, dz = ((float) FabricatorBlock.headZ(t) - REST_Z) / 16f;
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(FabricatorBlock.FACING));
        // the part on the bed: one more layer every 20 ticks of work
        int layers = (int) Math.min(MAX_LAYERS, 1 + (gt - be.printStart) / 20);
        var layer = ModelDraw.model(MachineModelsClient.PRINT_LAYER);
        for (int i = 0; i < layers; i++) {
            ModelDraw.draw(p, vc, layer, 1, 1, 1, 1, light, overlay);
            ModelDraw.translate(p, 0, LAYER / 16f, 0);
        }
        saved.restore(p);
        saved.save(p);
        ModelDraw.face(p, state.getValue(FabricatorBlock.FACING));
        ModelDraw.translate(p, 0, 0, dz);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_BRIDGE), 1, 1, 1, 1, light, overlay);
        ModelDraw.translate(p, dx, 0, 0);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_HEAD), 1, 1, 1, 1, light, overlay);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_NOZZLE), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
