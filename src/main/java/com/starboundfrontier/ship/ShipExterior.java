package com.starboundfrontier.ship;

import com.starboundfrontier.registry.SBEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Creates, finds and restores the parked exterior of a crewed spacecraft. */
public final class ShipExterior {

    private ShipExterior() {}

    /**
     * Places the exterior at {@code pos} and records the ship as parked there. Any previous exterior is removed; a stale
     * one that is currently unloaded removes itself when it next loads (its id no longer matches the record).
     */
    public static SpacecraftEntity spawn(ServerLevel level, SpacecraftRecord record, Vec3 pos, float yaw,
                                         @Nullable BlockPos clamp, boolean arriving) {
        SpacecraftEntity previous = find(level.getServer(), record);
        if (previous != null) previous.discard();
        SpacecraftEntity entity = SBEntities.forHull(record.hull()).create(level);
        if (entity == null) throw new IllegalStateException("cannot create spacecraft entity");
        entity.bind(record, arriving ? SpacecraftEntity.PHASE_ARRIVING : SpacecraftEntity.PHASE_PARKED);
        entity.setRestPosition(pos);
        entity.moveTo(pos.x, arriving ? pos.y + SpacecraftEntity.ARRIVAL_HEIGHT : pos.y, pos.z, yaw, 0);
        level.addFreshEntity(entity);
        record.setExteriorId(entity.getUUID());
        record.setLocation(new ShipLocation(clamp != null ? ShipLocation.Status.DOCKED : ShipLocation.Status.LANDED,
            level.dimension(), BlockPos.containing(pos), yaw, clamp));
        return entity;
    }

    /** The current exterior if its chunk is loaded. */
    @Nullable
    public static SpacecraftEntity find(MinecraftServer server, SpacecraftRecord record) {
        if (record.exteriorId() == null) return null;
        ServerLevel level = server.getLevel(record.location().dimension());
        if (level == null) return null;
        Entity entity = level.getEntity(record.exteriorId());
        return entity instanceof SpacecraftEntity ship ? ship : null;
    }

    /**
     * Recovery: makes sure a parked ship has a visible exterior at its recorded location (e.g. after the entity was
     * killed by a command or lost to a mod conflict). Safe because the exterior holds no state.
     */
    public static void ensure(ServerLevel level, SpacecraftRecord record) {
        if (!record.location().parked() || !level.dimension().equals(record.location().dimension())) return;
        BlockPos pos = record.location().pos();
        // Only once the chunk's entities are loaded: otherwise a perfectly good exterior may simply not be visible yet.
        if (!level.isLoaded(pos) || !level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(pos))) return;
        if (find(level.getServer(), record) != null) return;
        // Includes the descent column: an exterior still playing its arrival animation is above its rest position.
        List<SpacecraftEntity> nearby = level.getEntitiesOfClass(SpacecraftEntity.class,
            new AABB(pos).inflate(6, SpacecraftEntity.ARRIVAL_HEIGHT + 8, 6),
            e -> e.shipId().map(record.id()::equals).orElse(false));
        if (!nearby.isEmpty()) return;
        spawn(level, record, Vec3.atBottomCenterOf(pos), record.location().yaw(), record.location().clamp(), false);
    }
}
