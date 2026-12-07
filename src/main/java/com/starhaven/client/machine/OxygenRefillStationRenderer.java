package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.BlockEventClock;
import com.starhaven.oxygen.OxygenRefillStationBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Suit Refill Station's hose reel and screen flash, driven only by the refill moment the server sends as a block
 * event ({@link BlockEventClock#FLASH}, fired where the station really moves oxygen into a suit, tank or shelter pack):
 * the reel turns once in one second (the artist's {@code refill} clip: 360° about x in 20 ticks, linear) and the screen
 * flashes bright and fades over about half a second. Between refills the reel stands at rest. The screen itself, lit
 * while the network holds oxygen, is baked ({@code lit}/{@code unlit}). Model: batch b03 {@code ber_reel}, modelled in
 * place at rest about its pivot (14, 8, 8); the flash draws the {@code lit} layer again, additively and 0.05 px in front
 * (no z-fighting). Culled beyond 32 blocks.
 */
public class OxygenRefillStationRenderer implements BlockEntityRenderer<OxygenRefillStationBlockEntity> {

    /** Reel pivot, north-facing model px (the {@code reel} group's origin in the delivered model; notes.md). */
    private static final float RX = 14f, RY = 8f, RZ = 8f;
    /** One turn, ticks (the delivered clip). */
    private static final float TURN = 20f;
    /** Screen flash, ticks. */
    private static final float FLASH = 12f;
    private static final RenderType GLOW = RenderType.eyes(TextureAtlas.LOCATION_BLOCKS);
    private final ModelDraw.Saved saved = new ModelDraw.Saved();

    public OxygenRefillStationRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(OxygenRefillStationBlockEntity be, float partial, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
        BlockState state = be.getBlockState();
        if (be.getLevel() == null || !state.hasProperty(MachineBlock.FACING)) return;
        float since = be.events().ticksSince(be.getLevel(), BlockEventClock.FLASH) + partial;
        float turn = Math.max(0f, Math.min(1f, since / TURN));

        PoseStack.Pose p = stack.last();
        saved.save(p);
        ModelDraw.face(p, state.getValue(MachineBlock.FACING));
        if (since < FLASH) {
            float k = 1f - since / FLASH;
            k *= k;
            ModelDraw.translate(p, 0, 0, -0.05f / 16f);
            ModelDraw.draw(p, buffers.getBuffer(GLOW), ModelDraw.model(MachineModelsClient.REFILL_SCREEN), k, k, k, 1,
                LightTexture.FULL_BRIGHT, overlay, LightTexture.FULL_BRIGHT);
            ModelDraw.translate(p, 0, 0, 0.05f / 16f);
        }
        VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
        ModelDraw.translate(p, RX / 16f, RY / 16f, RZ / 16f);
        ModelDraw.rotateX(p, (float) Math.toRadians(-360f * turn));
        ModelDraw.translate(p, -RX / 16f, -RY / 16f, -RZ / 16f);
        ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.REFILL_REEL), 1, 1, 1, 1, light, overlay);
        saved.restore(p);
    }

    @Override
    public int getViewDistance() {
        return 32;
    }
}
