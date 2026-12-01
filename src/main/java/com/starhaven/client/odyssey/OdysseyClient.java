package com.starhaven.client.odyssey;

import com.starhaven.odyssey.OdysseyDecor;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;

/** Client side of the Odyssey's decor (workstream O-art): render layers and the deck-map screen hook. */
public final class OdysseyClient {

    private OdysseyClient() {}

    public static void init() {
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.translucent(), OdysseyDecor.HANGAR_FIELD, OdysseyDecor.VIEWPORT);
        OdysseyDecor.openDeckMap = pos -> Minecraft.getInstance().setScreen(new DeckMapScreen());
    }
}
