package com.starboundfrontier.spacecraft;

import com.starboundfrontier.travel.FlightController;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import net.minecraft.network.chat.Component;

/** Shipyard view of an Ad Astra basic rocket: its loadout lives on the entity (Stage 1 behaviour). */
public record RocketTarget(Rocket rocket) implements ShipTarget {

    @Override public HullType hull() { return HullType.forTier(rocket.tier()); }
    @Override public SpacecraftLoadout loadout() { return SpacecraftHolder.of(rocket).sbf$getLoadout(); }
    @Override public void setLoadout(SpacecraftLoadout loadout) { SpacecraftHolder.of(rocket).sbf$setLoadout(loadout); }
    @Override public long fuelMb() { return FlightController.fuelMb(rocket); }
    @Override public long oxygenMb() { return 0; }
    /** Components never change an Ad Astra rocket's own 8-slot hold. */
    @Override public boolean holdEmptyFrom(int slots) { return true; }

    @Override
    public boolean serviceable() {
        return rocket.isAlive() && !rocket.isLaunching() && !rocket.hasLaunched() && !rocket.isVehicle();
    }

    @Override
    public void clearCourse() {
        SpacecraftHolder.of(rocket).sbf$setFlightPlan(null);
    }

    @Override
    public Component displayName() {
        return rocket.hasCustomName() ? rocket.getCustomName() : rocket.getName();
    }
}
