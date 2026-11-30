package com.starboundfrontier.navigation;

import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Navigation view of an Ad Astra basic rocket (Stage 1 behaviour). */
public record RocketContext(Rocket rocket) implements ShipContext {
    @Override public String key() { return "rocket:" + rocket.getId(); }
    @Override public boolean crewed() { return false; }
    @Override public HullType hull() { return HullType.forTier(rocket.tier()); }
    @Override public SpacecraftStats stats() { return FlightController.stats(rocket); }
    @Override public long fuelMb() { return FlightController.fuelMb(rocket); }
    @Override public FluidResource fuel() { return FlightController.fuelResource(rocket); }
    @Override public long energy() { return 0; }
    @Override public ResourceKey<Level> dimension() { return rocket.level().dimension(); }
    @Override public BlockPos position() { return rocket.blockPosition(); }
    @Override public @Nullable FlightPlan plan() { return SpacecraftHolder.of(rocket).sbf$getFlightPlan(); }
    @Override public void setPlan(@Nullable FlightPlan plan) { SpacecraftHolder.of(rocket).sbf$setFlightPlan(plan); }
    @Override public String name() { return rocket.hasCustomName() ? rocket.getCustomName().getString() : ""; }
}
