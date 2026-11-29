package com.starboundfrontier.spacecraft;

import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import org.jetbrains.annotations.Nullable;

/**
 * Duck interface mixed into Ad Astra's {@link Rocket}. All Starbound Frontier spacecraft state lives on the rocket
 * entity itself (and on the rocket item while it is not placed), so there is exactly one authoritative copy.
 */
public interface SpacecraftHolder {

    SpacecraftLoadout sbf$getLoadout();

    void sbf$setLoadout(SpacecraftLoadout loadout);

    @Nullable
    FlightPlan sbf$getFlightPlan();

    void sbf$setFlightPlan(@Nullable FlightPlan plan);

    /** Ticks spent in the travel state so far (-1 when not travelling). */
    int sbf$getTransitTicks();

    void sbf$setTransitTicks(int ticks);

    /** Effective fuel capacity in millibuckets, from hull + components. */
    long sbf$getFuelCapacity();

    /** Called once {@code Entity.load} has finished (after Fabric attachments are restored). */
    void sbf$afterLoad();

    static SpacecraftHolder of(Rocket rocket) {
        return (SpacecraftHolder) rocket;
    }
}
