package com.starhaven.registry;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {

    /** Blocks power flows through: cables, every power block, habitat hull. */
    public static final TagKey<Block> POWER_CONDUCTORS = TagKey.create(Registries.BLOCK, Starhaven.id("power_conductors"));

    private ModTags() {}
}
