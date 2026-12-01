package com.starhaven.oxygen;

/**
 * A breathing-air reservoir that people draw from directly: a spacecraft cabin, a vehicle cab, a vessel. Like every
 * oxygen store it is only ever filled by moving oxygen out of somewhere else.
 */
public interface OxygenReservoir {

    int oxygen();

    int oxygenCapacity();

    /** Removes up to {@code amount}; returns what was removed. */
    int takeOxygen(int amount);

    /** Adds up to {@code amount}; returns what was accepted. */
    int putOxygen(int amount);

    default int oxygenRoom() {
        return Math.max(0, oxygenCapacity() - oxygen());
    }
}
