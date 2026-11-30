package com.starboundfrontier.navigation;

import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Navigation view of a crewed spacecraft record (usable from its interior while the exterior is unloaded). */
public record RecordContext(SpacecraftRecord record) implements ShipContext {
    @Override public String key() { return "ship:" + record.id(); }
    @Override public boolean crewed() { return true; }
    @Override public HullType hull() { return record.hull(); }
    @Override public SpacecraftStats stats() { return record.stats(); }
    @Override public long fuelMb() { return record.fuelMb(); }
    @Override public FluidResource fuel() { return record.fuel(); }
    @Override public long energy() { return record.energy(); }
    @Override public ResourceKey<Level> dimension() { return record.location().dimension(); }
    @Override public BlockPos position() { return record.location().pos(); }
    @Override public @Nullable FlightPlan plan() { return record.plan(); }
    @Override public void setPlan(@Nullable FlightPlan plan) { record.setPlan(plan); }
    @Override public String name() { return record.name(); }
}
