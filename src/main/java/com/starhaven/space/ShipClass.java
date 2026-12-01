package com.starhaven.space;

import net.minecraft.network.chat.Component;

/**
 * The three spacecraft. Stats are base values; installed upgrades change them (see {@link ShipStats}).
 *
 * @param fuelFactor     multiplier on the base route fuel (Skylark = 1)
 * @param width          footprint across the hull in blocks (docking pads must have room)
 * @param length         footprint along the hull in blocks
 * @param surfaceWear    hull integrity lost per launch from a planetary surface (orbit departures cost 1)
 * @param energyCapacity onboard battery (only vessels with life support use energy)
 */
public enum ShipClass {
    SKYLARK(1_000, 18, 1, 1.0, 3, 5, 3, 0),
    KESTREL(2_400, 27, 3, 0.8, 4, 7, 3, 0),
    WAYFARER(6_000, 0, 4, 1.6, 7, 15, 5, 60_000),
    /** Stage 5: the Condor dropship, a pilot and five passengers for crews travelling together. */
    CONDOR(3_200, 18, 3, 1.25, 7, 9, 4, 0);

    public final int fuelCapacity;
    public final int cargoSlots;
    public final int upgradeSlots;
    public final double fuelFactor;
    public final int width;
    public final int length;
    public final int surfaceWear;
    public final int energyCapacity;

    ShipClass(int fuelCapacity, int cargoSlots, int upgradeSlots, double fuelFactor, int width, int length, int surfaceWear,
              int energyCapacity) {
        this.fuelCapacity = fuelCapacity;
        this.cargoSlots = cargoSlots;
        this.upgradeSlots = upgradeSlots;
        this.fuelFactor = fuelFactor;
        this.width = width;
        this.length = length;
        this.surfaceWear = surfaceWear;
        this.energyCapacity = energyCapacity;
    }

    public String id() {
        return name().toLowerCase();
    }

    public Component displayName() {
        return Component.translatable("ship.starhaven." + id());
    }

    public Component role() {
        return Component.translatable("ship.starhaven." + id() + ".role");
    }

    /** Nose-up pitch in degrees while climbing out (0 for vessels that climb level). Shared by renderer and seat. */
    public double flightPitch() {
        return switch (this) { case SKYLARK -> 8.0; case KESTREL -> 6.0; case WAYFARER, CONDOR -> 0.0; };
    }

    /** Height of the pitch pivot above the pad, in blocks. */
    public double pitchPivot() {
        return switch (this) { case SKYLARK -> 1.4; case KESTREL -> 1.5; case WAYFARER -> 2.0; case CONDOR -> 1.8; };
    }

    /** Third-person camera distance while seated: far enough back to frame the whole hull. */
    public double cameraDistance() {
        return switch (this) { case SKYLARK -> 7.5; case KESTREL -> 9.0; case WAYFARER -> 14.0; case CONDOR -> 12.0; };
    }

    /** Distance from a docking port to the centre of a parked ship of this class. */
    public double padDistance() {
        return width / 2.0 + 1.5;
    }

    /** Shuttles are entities you board and fly (Skylark, Kestrel, Condor); the Wayfarer is a walk-in vessel. */
    public boolean shuttle() {
        return this != WAYFARER;
    }

    /** Can carry an Interstellar Drive and cross between stars. */
    public boolean interstellarCapable() {
        return this == WAYFARER;
    }

    public static ShipClass byId(String id) {
        for (ShipClass c : values()) if (c.id().equals(id)) return c;
        return SKYLARK;
    }
}
