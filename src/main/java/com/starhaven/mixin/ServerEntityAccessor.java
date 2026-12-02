package com.starhaven.mixin;

import net.minecraft.server.level.ServerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Vanilla sends an absolute position (a teleport packet, which also resets every client's position base) once this
 * counter passes 400; {@code ship.TrackerSync} sets it to send one on the next update.
 */
@Mixin(ServerEntity.class)
public interface ServerEntityAccessor {

    @Accessor("teleportDelay")
    int starhaven$teleportDelay();

    @Accessor("teleportDelay")
    void starhaven$setTeleportDelay(int ticks);
}
