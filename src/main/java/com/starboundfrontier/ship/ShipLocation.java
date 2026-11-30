package com.starboundfrontier.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * Where a crewed spacecraft is parked. The airlock always exits here; while {@link Status#IN_TRANSIT} it is sealed.
 *
 * @param clamp the Docking Clamp it rests on, if any
 */
public record ShipLocation(Status status, ResourceKey<Level> dimension, BlockPos pos, float yaw, @Nullable BlockPos clamp) {

    public enum Status { LANDED, DOCKED, IN_TRANSIT }

    public ShipLocation inTransit() {
        return new ShipLocation(Status.IN_TRANSIT, dimension, pos, yaw, clamp);
    }

    public boolean parked() {
        return status != Status.IN_TRANSIT;
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putString("Status", status.name());
        t.putString("Dim", dimension.location().toString());
        t.putLong("Pos", pos.asLong());
        t.putFloat("Yaw", yaw);
        if (clamp != null) t.putLong("Clamp", clamp.asLong());
        return t;
    }

    public static ShipLocation fromTag(CompoundTag t) {
        Status status = Status.LANDED;
        try { status = Status.valueOf(t.getString("Status")); } catch (IllegalArgumentException ignored) {}
        ResourceLocation dim = ResourceLocation.tryParse(t.getString("Dim"));
        return new ShipLocation(status, ResourceKey.create(Registries.DIMENSION, dim == null ? Level.OVERWORLD.location() : dim),
            BlockPos.of(t.getLong("Pos")), t.getFloat("Yaw"), t.contains("Clamp") ? BlockPos.of(t.getLong("Clamp")) : null);
    }
}
