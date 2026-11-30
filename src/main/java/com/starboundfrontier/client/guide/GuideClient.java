package com.starboundfrontier.client.guide;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.item.FieldGuideItem;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/** Client wiring for the Frontier Field Guide. Called once from the client entrypoint. */
public final class GuideClient {

    private static final ResourceLocation RELOAD_ID = StarboundFrontier.id("field_guide");
    private static boolean initialised;

    private GuideClient() {}

    public static void init() {
        if (initialised) return;
        initialised = true;
        FieldGuideItem.openScreen = () -> Minecraft.getInstance().setScreen(new GuideScreen());
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new SimpleSynchronousResourceReloadListener() {
            @Override
            public ResourceLocation getFabricId() {
                return RELOAD_ID;
            }

            @Override
            public void onResourceManagerReload(ResourceManager manager) {
                GuideBook.invalidate();
            }
        });
    }
}
