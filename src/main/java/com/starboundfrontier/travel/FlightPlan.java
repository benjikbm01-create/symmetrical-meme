package com.starboundfrontier.travel;

import net.minecraft.nbt.CompoundTag;

import java.util.Optional;

/**
 * A confirmed course stored on the rocket entity.
 *
 * @param destination where the rocket will go after leaving the atmosphere
 * @param plannedFuel fuel cost (mB) at the time the course was confirmed; the real cost is recomputed at launch in
 *                    case cargo or fuel grade changed
 * @param burnedFuel  fuel actually extracted at ignition (0 until launched)
 */
public record FlightPlan(Destination destination, long plannedFuel, long burnedFuel) {

    public FlightPlan withBurned(long burned) {
        return new FlightPlan(destination, plannedFuel, burned);
    }

    public CompoundTag toTag() {
        CompoundTag tag = destination.toTag();
        tag.putLong("PlannedFuel", plannedFuel);
        tag.putLong("BurnedFuel", burnedFuel);
        return tag;
    }

    public static Optional<FlightPlan> fromTag(CompoundTag tag) {
        return Destination.fromTag(tag).map(d -> new FlightPlan(d, tag.getLong("PlannedFuel"), tag.getLong("BurnedFuel")));
    }
}
