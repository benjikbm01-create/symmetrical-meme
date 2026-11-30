package com.starboundfrontier.spacecraft;

/**
 * Engineering properties of an installable spacecraft component.
 *
 * @param slot                 which loadout slot the component occupies
 * @param mass                 tonnes added to the spacecraft's dry mass (negative for weight-saving parts)
 * @param massMultiplier       multiplier applied to the hull's own dry mass (structural parts); 1 for most parts
 * @param fuelCapacity         millibuckets of tankage added
 * @param vacuumEfficiency     engines: efficiency multiplier in vacuum (transfer burns, airless ascent/descent)
 * @param atmosphericEfficiency engines: efficiency multiplier when climbing through / braking in a dense atmosphere
 * @param ascentMultiplier     engines: multiplier on the ascent delta-v (high thrust reduces gravity losses)
 * @param installClass         where the component may be installed or removed
 * @param minTier              minimum hull tier able to mount it
 * @param transferMultiplier   modules: multiplier on transfer and docking delta-v (guidance, better trajectories)
 * @param aerobrakeMultiplier  modules: multiplier on how much of a landing the atmosphere absorbs (heat shields)
 */
public record ComponentStats(
    Slot slot,
    double mass,
    double massMultiplier,
    long fuelCapacity,
    double vacuumEfficiency,
    double atmosphericEfficiency,
    double ascentMultiplier,
    InstallClass installClass,
    int minTier,
    double transferMultiplier,
    double aerobrakeMultiplier
) {
    /** The stock chemical engine every hull ships with when the engine slot is empty. */
    public static final ComponentStats STOCK_ENGINE = new ComponentStats(Slot.ENGINE, 0, 1, 0, 1.0, 1.0, 1.0, InstallClass.GROUND, 1, 1, 1);

    public enum Slot { ENGINE, MODULE }

    public enum InstallClass {
        /** Can be installed by a Shipyard Console anywhere. */
        GROUND,
        /** Needs zero-gravity assembly: only a Shipyard Console in an orbital dimension can install or remove it. */
        ORBITAL
    }

    public static ComponentStats engine(double mass, double vacuumEff, double atmosphericEff, double ascentMult, InstallClass install, int minTier) {
        return new ComponentStats(Slot.ENGINE, mass, 1, 0, vacuumEff, atmosphericEff, ascentMult, install, minTier, 1, 1);
    }

    public static ComponentStats tank(double mass, long capacity, InstallClass install, int minTier) {
        return new ComponentStats(Slot.MODULE, mass, 1, capacity, 1, 1, 1, install, minTier, 1, 1);
    }

    public static ComponentStats structure(double massMultiplier, InstallClass install, int minTier) {
        return new ComponentStats(Slot.MODULE, 0, massMultiplier, 0, 1, 1, 1, install, minTier, 1, 1);
    }

    /** Avionics: cheaper transfers through better trajectories. */
    public static ComponentStats avionics(double mass, double transferMult, InstallClass install, int minTier) {
        return new ComponentStats(Slot.MODULE, mass, 1, 0, 1, 1, 1, install, minTier, transferMult, 1);
    }

    /** Heat shield: lets the atmosphere absorb more of every landing (no effect on airless bodies). */
    public static ComponentStats heatShield(double mass, double aerobrakeMult, InstallClass install, int minTier) {
        return new ComponentStats(Slot.MODULE, mass, 1, 0, 1, 1, 1, install, minTier, 1, aerobrakeMult);
    }
}
