package com.starhaven.registry;

import com.mojang.serialization.Codec;
import com.starhaven.Starhaven;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

public final class ModDataComponents {

    /** Oxygen stored in a tank, in ticks of breathing. */
    public static final DataComponentType<Integer> OXYGEN = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("oxygen"),
        DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    /** Energy kept in a broken battery. */
    public static final DataComponentType<Long> ENERGY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("energy"),
        DataComponentType.<Long>builder().persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG).build());
    /** Habitat module chosen in the builder. */
    public static final DataComponentType<String> SELECTED_MODULE = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Starhaven.id("selected_module"),
        DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());

    private ModDataComponents() {}

    public static void init() {}
}
