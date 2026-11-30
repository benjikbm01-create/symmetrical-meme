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

    /** Condition (0-1000) of a used spacecraft component taken out of a ship; absent = new (100 %). */
    public static final DataComponentType<Integer> CONDITION = Registry.register(
        BuiltInRegistries.DATA_COMPONENT_TYPE, StarboundFrontier.id("component_condition"),
        DataComponentType.<Integer>builder()
            .persistent(com.mojang.serialization.Codec.intRange(0, SpacecraftLoadout.FULL))
            .networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
            .build());

    private SBDataComponents() {}

    public static void init() {}
}
