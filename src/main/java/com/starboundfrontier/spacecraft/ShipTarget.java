package com.starboundfrontier.spacecraft;

import net.minecraft.network.chat.Component;

/**
 * Something the Shipyard Console can service: an Ad Astra basic rocket (state on the entity) or a crewed spacecraft
 * (state in its {@link com.starboundfrontier.ship.SpacecraftRecord}).
 */
public interface ShipTarget {

    HullType hull();

    SpacecraftLoadout loadout();

    void setLoadout(SpacecraftLoadout loadout);

    long fuelMb();

    long oxygenMb();

    /** Whether hold slots at index {@code >= slots} are all empty (needed before removing a cargo module). */
    boolean holdEmptyFrom(int slots);

    /** Still present, parked and not travelling. */
    boolean serviceable();

    Component displayName();

    /** A refit invalidates the filed course (its compatibility and cost must be re-checked). */
    void clearCourse();
}
