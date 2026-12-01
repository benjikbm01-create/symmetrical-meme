package com.starhaven.registry;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {

    /** Blocks power flows through: cables, every power block, habitat hull. */
    public static final TagKey<Block> POWER_CONDUCTORS = TagKey.create(Registries.BLOCK, Starhaven.id("power_conductors"));
    /** Blocks that join oxygen networks: oxygen pipes, oxygen machines, habitat hull, docking ports, charging pads. */
    public static final TagKey<Block> OXYGEN_CONDUCTORS = TagKey.create(Registries.BLOCK, Starhaven.id("oxygen_conductors"));

    private ModTags() {}
}
