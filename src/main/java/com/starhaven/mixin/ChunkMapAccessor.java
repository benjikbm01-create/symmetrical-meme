package com.starhaven.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The entity trackers by entity id (used by {@code ship.TrackerSync}). */
@Mixin(ChunkMap.class)
public interface ChunkMapAccessor {

    @SuppressWarnings("rawtypes")
    @Accessor("entityMap")
    Int2ObjectMap starhaven$entityMap();
}
