package com.starhaven.client.automation;

import com.starhaven.automation.AutomationBlocks;
import com.starhaven.automation.AutomationContent;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/** Stage 7G client side: the machines' screens, their render layer and the work-area outlines. */
public final class AutomationClient {

    private AutomationClient() {}

    public static void init() {
        MenuScreens.register(AutomationContent.CROP_HARVESTER_MENU, CropHarvesterScreen::new);
        MenuScreens.register(AutomationContent.EXCAVATOR_MENU, ExcavatorScreen::new);
        MenuScreens.register(AutomationContent.TRANSFER_NODE_MENU, TransferNodeScreen::new);
        MenuScreens.register(AutomationContent.SORTING_HUB_MENU, SortingHubScreen::new);
        MenuScreens.register(AutomationContent.STORAGE_VAULT_MENU, StorageVaultScreen::new);
        MenuScreens.register(AutomationContent.INDUCTION_FURNACE_MENU, InductionFurnaceScreen::new);
        MenuScreens.register(AutomationContent.AUTO_FABRICATOR_MENU, AutoFabricatorScreen::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), AutomationBlocks.CROP_HARVESTER, AutomationBlocks.EXCAVATOR,
            AutomationBlocks.TRANSFER_NODE, AutomationBlocks.SORTING_HUB, AutomationBlocks.STORAGE_VAULT, AutomationBlocks.INDUCTION_FURNACE,
            AutomationBlocks.AUTO_FABRICATOR);
        BlockEntityRenderers.register(AutomationContent.CROP_HARVESTER_BE, AreaRenderer::new);
        BlockEntityRenderers.register(AutomationContent.EXCAVATOR_BE, AreaRenderer::new);
    }
}
