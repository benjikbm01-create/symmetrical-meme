package com.starhaven.ship;

import com.starhaven.mixin.ChunkMapAccessor;
import com.starhaven.mixin.ServerEntityAccessor;
import com.starhaven.mixin.TrackedEntityAccessor;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Hotfix 0.5.1: makes an entity's tracker send an absolute position (vanilla's teleport packet) on its next update.
 * <p>
 * While a player's client steers a vehicle, vanilla 1.21.1's client ignores the server's relative move packets for it
 * <em>without</em> updating its position base, so when the server takes the vehicle back every later relative move is
 * decoded from a stale base (the ship jumped back to where the flight began and the camera shook until the next
 * periodic teleport or a relog). The tracker's own teleport packet sets the base on both sides at once, it is sent in
 * order before the state that hands control over, and it goes out even if the entity does not tick that moment.
 */
public final class TrackerSync {

    private TrackerSync() {}

    /** Server: the next tracker update of {@code entity} sends its absolute position to everyone who sees it. */
    public static void absoluteNext(Entity entity) {
        ServerEntity tracker = tracker(entity);
        if (tracker != null) ((ServerEntityAccessor) tracker).starhaven$setTeleportDelay(1_000);
    }

    /** Server: whether an absolute position is still due (for tests). */
    public static boolean absolutePending(Entity entity) {
        ServerEntity tracker = tracker(entity);
        return tracker != null && ((ServerEntityAccessor) tracker).starhaven$teleportDelay() > 400;
    }

    @Nullable
    private static ServerEntity tracker(Entity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return null;
        Object tracked = ((ChunkMapAccessor) level.getChunkSource().chunkMap).starhaven$entityMap().get(entity.getId());
        return tracked instanceof TrackedEntityAccessor t ? t.starhaven$serverEntity() : null;
    }
}
