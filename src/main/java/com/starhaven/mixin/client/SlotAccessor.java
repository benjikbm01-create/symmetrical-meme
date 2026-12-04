package com.starhaven.mixin.client;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Stage 7 GUI: full-screen menu screens lay their slots out from the space they have, so the client moves where a
 * slot is drawn and clicked (the client's own copy of the menu; the server never reads these positions).
 */
@Mixin(Slot.class)
public interface SlotAccessor {

    @Mutable
    @Accessor("x")
    void starhaven$setX(int x);

    @Mutable
    @Accessor("y")
    void starhaven$setY(int y);
}
