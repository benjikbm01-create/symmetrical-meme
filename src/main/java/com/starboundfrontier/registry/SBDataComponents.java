package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class SBDataComponents {

    /** Installed spacecraft components, carried on Ad Astra rocket items. */
    public static final DataComponentType<SpacecraftLoadout> LOADOUT = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, StarboundFrontier.id("spacecraft_loadout"),
        DataComponentType.<SpacecraftLoadout>builder()
            .persistent(SpacecraftLoadout.CODEC)
            .networkSynchronized(SpacecraftLoadout.STREAM_CODEC)
            .build());

    private SBDataComponents() {}

    public static void init() {}
}
