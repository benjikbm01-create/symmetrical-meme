package com.starhaven;

import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Starhaven: a lone-astronaut space survival adventure. */
public final class Starhaven implements ModInitializer {

    public static final String MOD_ID = "starhaven";
    public static final Logger LOG = LoggerFactory.getLogger("Starhaven");

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        LOG.info("Starhaven initialising");
    }
}
