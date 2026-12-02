package com.starhaven.mixin.client;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets {@link KeyMappingMixin} hand a key press to the flight key it belongs to. */
@Mixin(KeyMapping.class)
public interface KeyMappingAccessor {

    @Accessor("clickCount")
    int starhaven$getClickCount();

    @Accessor("clickCount")
    void starhaven$setClickCount(int count);
}
