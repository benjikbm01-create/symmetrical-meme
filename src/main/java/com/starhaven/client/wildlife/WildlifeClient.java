package com.starhaven.client.wildlife;

import com.starhaven.wildlife.AlienFlora;
import com.starhaven.wildlife.AlienSapling;
import com.starhaven.wildlife.WildBlocks;
import com.starhaven.wildlife.WildlifeContent;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;

/**
 * Stage 7F client side: the Galley screen, the saplings' cut-out layer, the hunters' renderers, and one tooltip line on
 * every alien plant saying how it grows at home (its liking).
 */
public final class WildlifeClient {

    private WildlifeClient() {}

    public static void init() {
        MenuScreens.register(WildlifeContent.GALLEY_MENU, GalleyScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), WildBlocks.PARASOL_SPROUT, WildBlocks.CLOUDWOOD_SAPLING,
            WildBlocks.GLOWWOOD_SAPLING, WildBlocks.SPIRALPALM_SPROUT, WildBlocks.GLOOMWOOD_SAPLING, WildBlocks.LUMICAP_SPORE);
        WildlifeCreatures.init();
        ItemTooltipCallback.EVENT.register((stack, ctx, type, lines) -> {
            if (!(stack.getItem() instanceof BlockItem bi)) return;
            if (bi.getBlock() instanceof AlienSapling) return;              // saplings say it in their own tooltip
            AlienFlora.Liking liking = AlienFlora.liking(bi.getBlock());
            if (liking != null) lines.add(Component.translatable("tooltip.starhaven.liking." + liking.key()).withStyle(ChatFormatting.DARK_GREEN));
        });
    }
}
