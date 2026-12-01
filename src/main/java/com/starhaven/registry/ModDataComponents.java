package com.starhaven.registry;

import com.mojang.serialization.Codec;
import com.starhaven.Starhaven;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModDataComponents {

    /** Pre-Stage-4 oxygen in a tank or shelter pack, in ticks of breathing. Only read to convert old items (kept registered
     *  so old saves load); never written any more. */
    public static final DataComponentType<Integer> OXYGEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("oxygen"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** O₂ units (1 unit = 1 s of breathing) in a portable tank, shelter pack or a broken oxygen storage tank. */
    public static final DataComponentType<Integer> O2 = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("o2"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Energy kept in a broken battery. */
    public static final DataComponentType<Long> ENERGY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("energy"),
        DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    /** Habitat module chosen in the builder. */
    public static final DataComponentType<String> SELECTED_MODULE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("selected_module"),
        DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    /** Fuel kept in a broken Fuel Storage Tank. */
    public static final DataComponentType<Integer> FUEL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("fuel"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Habitat Builder rotation choice (R key). */
    public static final DataComponentType<Integer> BUILDER_TURN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("builder_turn"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Modules installed in a spacesuit chestplate. */
    public static final DataComponentType<java.util.List<String>> SUIT_MODULES = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Starhaven.id("suit_modules"), DataComponentType.<java.util.List<String>>builder().persistent(Codec.STRING.listOf())
            .networkSynchronized(ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list())).build());

    /** Water in a Water Canister (units; 1 unit = one tray watering). */
    public static final DataComponentType<Integer> WATER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("water"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** What a Resource Detector is tuned to (block id). */
    public static final DataComponentType<String> DETECTOR_TARGET = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Starhaven.id("detector_target"), DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    /** Jetpack propellant in a spacesuit chestplate (ticks of thrust). */
    public static final DataComponentType<Integer> JETPACK_FUEL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("jetpack_fuel"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

    private ModDataComponents() {}

    public static void init() {}
}
