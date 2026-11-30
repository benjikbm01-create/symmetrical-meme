package com.starboundfrontier.navigation;

import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** What navigation needs from a spacecraft, independent of whether it is an Ad Astra rocket or a crewed ship. */
public interface ShipContext {

    /** Stable key for packets: {@code rocket:<entity id>} or {@code ship:<uuid>}. */
    String key();

    boolean crewed();

    HullType hull();

    SpacecraftStats stats();

    long fuelMb();

    FluidResource fuel();

    /** Current energy (crewed ships; basic rockets report 0 and need none). */
    long energy();

    ResourceKey<Level> dimension();

    BlockPos position();

    @Nullable FlightPlan plan();

    void setPlan(@Nullable FlightPlan plan);

    String name();
}
