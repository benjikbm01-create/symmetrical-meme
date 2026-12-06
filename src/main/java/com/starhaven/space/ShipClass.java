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
    CONDOR(3_200, 18, 3, 1.25, 7, 9, 4, 0),
    /**
     * Stage 6: the Odyssey expedition flagship. A walk-in home for a whole crew that never lands: it travels orbit to
     * orbit (and between stars with an Interstellar Drive) while its shuttles carry people down. Huge tanks, battery
     * and air; three times a shuttle's base fuel per route (a Wayfarer burns 1.6 times).
     */
    ODYSSEY(30_000, 0, 8, 3.0, 30, 110, 7, 500_000);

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
        return switch (this) { case SKYLARK -> 8.0; case KESTREL -> 6.0; case WAYFARER, CONDOR, ODYSSEY -> 0.0; };
    }

    /** Height of the pitch pivot above the pad, in blocks. */
    public double pitchPivot() {
        return switch (this) { case SKYLARK -> 1.4; case KESTREL -> 1.5; case WAYFARER -> 2.0; case CONDOR -> 1.8; case ODYSSEY -> 4.0; };
    }

    /**
     * Stage 7J: how far the drawn hull is moved toward the tail, in blocks, so it sits centred on the ship's footprint
     * (the pad). The models were built with the nose further from the origin than the tail: the Skylark spans
     * z −54..+38 px (centre 8 px = 0.5 block nose-ward; drawn centred it overhangs each end of its 5-block pad by 6 px
     * instead of the nose by 14 px) and the Condor −87..+52 (centre 17.5 px nose-ward; centred it fits its 9-block pad
     * instead of the nose overhanging by 15 px). The Kestrel and the Wayfarer are already centred. The renderer moves
     * the model by this much and every seat moves with it (seats in {@code CockpitSeats} are model-relative).
     */
    public double drawnOffset() {
        return switch (this) { case SKYLARK -> 0.5; case CONDOR -> 1.09375; default -> 0.0; };
    }

    /** Third-person camera distance while seated: far enough back to frame the whole hull. */
    public double cameraDistance() {
        return switch (this) { case SKYLARK -> 7.5; case KESTREL -> 9.0; case WAYFARER -> 14.0; case CONDOR -> 12.0; case ODYSSEY -> 60.0; };
    }

    /** Distance from a docking port to the centre of a parked ship of this class. */
    public double padDistance() {
        return width / 2.0 + 1.5;
    }

    /** Shuttles are entities you board and fly (Skylark, Kestrel, Condor); the Wayfarer and the Odyssey are walk-in vessels. */
    public boolean shuttle() {
        return !vessel();
    }

    /** Walk-in vessels with a {@link VesselRecord} and an interior cell: the Wayfarer and (Stage 6) the Odyssey. */
    public boolean vessel() {
        return this == WAYFARER || this == ODYSSEY;
    }

    /** Can carry an Interstellar Drive and cross between stars. */
    public boolean interstellarCapable() {
        return this == WAYFARER || this == ODYSSEY;
    }

    /** Stage 6: never lands (orbit to orbit only; shuttles carry people down). */
    public boolean orbitOnly() {
        return this == ODYSSEY;
    }

    public static ShipClass byId(String id) {
        for (ShipClass c : values()) if (c.id().equals(id)) return c;
        return SKYLARK;
    }
}
