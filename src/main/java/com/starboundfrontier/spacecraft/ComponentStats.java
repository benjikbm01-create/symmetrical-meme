package com.starboundfrontier.spacecraft;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Engineering properties of an installable spacecraft component. Built with {@link #builder(ComponentCategory)}; every
 * value has a neutral default so new properties can be added later without touching existing components.
 * Condition is tracked per installed component in {@link SpacecraftLoadout} (0&ndash;1000).
 */
public final class ComponentStats {

    public enum InstallClass {
        /** Can be installed by a Shipyard Console anywhere. */
        GROUND,
        /** Needs zero-gravity assembly: only a Shipyard Console in an orbital dimension can install or remove it. */
        ORBITAL
    }

    /** The stock chemical engine built into basic rockets (Ad Astra tiers) when their engine mount is empty. */
    public static final ComponentStats STOCK_ENGINE = builder(ComponentCategory.ENGINE).lift(30).wear(30, 0).build();

    private final ComponentCategory category;
    private final double mass;
    private final double massMultiplier;
    private final long fuelCapacity;
    private final double vacuumEfficiency;
    private final double atmosphericEfficiency;
    private final double ascentMultiplier;
    private final InstallClass installClass;
    private final int minTier;
    private final double transferMultiplier;
    private final double aerobrakeMultiplier;
    private final double liftCapacity;
    private final int cargoSlots;
    private final long batteryCapacity;
    private final long solarGeneration;
    private final int heatProtection;
    private final int radiationProtection;
    private final long oxygenCapacity;
    private final boolean landingGear;
    private final boolean crewedOnly;
    @Nullable private final TagKey<Fluid> requiredFuel;
    private final int wearPerLaunch;
    private final int wearPerLanding;
    private final long launchEnergy;

    private ComponentStats(Builder b) {
        category = b.category;
        mass = b.mass;
        massMultiplier = b.massMultiplier;
        fuelCapacity = b.fuelCapacity;
        vacuumEfficiency = b.vacuumEfficiency;
        atmosphericEfficiency = b.atmosphericEfficiency;
        ascentMultiplier = b.ascentMultiplier;
        installClass = b.installClass;
        minTier = b.minTier;
        transferMultiplier = b.transferMultiplier;
        aerobrakeMultiplier = b.aerobrakeMultiplier;
        liftCapacity = b.liftCapacity;
        cargoSlots = b.cargoSlots;
        batteryCapacity = b.batteryCapacity;
        solarGeneration = b.solarGeneration;
        heatProtection = b.heatProtection;
        radiationProtection = b.radiationProtection;
        oxygenCapacity = b.oxygenCapacity;
        landingGear = b.landingGear;
        crewedOnly = b.crewedOnly;
        requiredFuel = b.requiredFuel;
        wearPerLaunch = b.wearPerLaunch;
        wearPerLanding = b.wearPerLanding;
        launchEnergy = b.launchEnergy;
    }

    public static Builder builder(ComponentCategory category) {
        return new Builder(category);
    }

    public ComponentCategory category() { return category; }
    /** Tonnes added to dry mass. */
    public double mass() { return mass; }
    /** Multiplier on the hull's own dry mass (structural parts). */
    public double massMultiplier() { return massMultiplier; }
    /** Millibuckets of tankage added. */
    public long fuelCapacity() { return fuelCapacity; }
    /** Engines: efficiency in vacuum. */
    public double vacuumEfficiency() { return vacuumEfficiency; }
    /** Engines: efficiency climbing through / braking in a dense atmosphere. */
    public double atmosphericEfficiency() { return atmosphericEfficiency; }
    /** Engines: multiplier on ascent delta-v (thrust reduces gravity losses). */
    public double ascentMultiplier() { return ascentMultiplier; }
    public InstallClass installClass() { return installClass; }
    /** Minimum hull rating (Ad Astra tier or crewed hull rating). */
    public int minTier() { return minTier; }
    /** Multiplier on transfer and docking delta-v. */
    public double transferMultiplier() { return transferMultiplier; }
    /** Multiplier on the share of a landing absorbed by the atmosphere. */
    public double aerobrakeMultiplier() { return aerobrakeMultiplier; }
    /** Engines: heaviest spacecraft (t) it can lift off a 1 g surface. Scales inversely with gravity. */
    public double liftCapacity() { return liftCapacity; }
    public int cargoSlots() { return cargoSlots; }
    public long batteryCapacity() { return batteryCapacity; }
    /** Energy per second while landed/docked in daylight under open sky. */
    public long solarGeneration() { return solarGeneration; }
    public int heatProtection() { return heatProtection; }
    public int radiationProtection() { return radiationProtection; }
    /** Oxygen reserve (mB) of a life-support unit; non-zero means it provides breathable interiors. */
    public long oxygenCapacity() { return oxygenCapacity; }
    public boolean landingGear() { return landingGear; }
    /** Only meaningful on crewed spacecraft (cargo bays, power, life support, landing gear). */
    public boolean crewedOnly() { return crewedOnly; }
    /** Engines that only burn a specific fuel; null = any rocket fuel. */
    @Nullable public TagKey<Fluid> requiredFuel() { return requiredFuel; }
    /** Condition (thousandths) lost per launch. */
    public int wearPerLaunch() { return wearPerLaunch; }
    /** Condition (thousandths) lost per atmospheric landing. */
    public int wearPerLanding() { return wearPerLanding; }
    /** Energy drawn from the spacecraft battery per launch (avionics). */
    public long launchEnergy() { return launchEnergy; }

    public static final class Builder {
        private final ComponentCategory category;
        private double mass;
        private double massMultiplier = 1;
        private long fuelCapacity;
        private double vacuumEfficiency = 1;
        private double atmosphericEfficiency = 1;
        private double ascentMultiplier = 1;
        private InstallClass installClass = InstallClass.GROUND;
        private int minTier = 1;
        private double transferMultiplier = 1;
        private double aerobrakeMultiplier = 1;
        private double liftCapacity;
        private int cargoSlots;
        private long batteryCapacity;
        private long solarGeneration;
        private int heatProtection;
        private int radiationProtection;
        private long oxygenCapacity;
        private boolean landingGear;
        private boolean crewedOnly;
        @Nullable private TagKey<Fluid> requiredFuel;
        private int wearPerLaunch;
        private int wearPerLanding;
        private long launchEnergy;

        private Builder(ComponentCategory category) { this.category = category; }

        public Builder mass(double t) { mass = t; return this; }
        public Builder hullMass(double multiplier) { massMultiplier = multiplier; return this; }
        public Builder tank(long mb) { fuelCapacity = mb; return this; }
        public Builder efficiency(double vacuum, double atmospheric) { vacuumEfficiency = vacuum; atmosphericEfficiency = atmospheric; return this; }
        public Builder ascent(double multiplier) { ascentMultiplier = multiplier; return this; }
        public Builder orbital() { installClass = InstallClass.ORBITAL; return this; }
        public Builder minTier(int tier) { minTier = tier; return this; }
        public Builder transfer(double multiplier) { transferMultiplier = multiplier; return this; }
        public Builder aerobrake(double multiplier) { aerobrakeMultiplier = multiplier; return this; }
        public Builder lift(double tonnes) { liftCapacity = tonnes; return this; }
        public Builder cargo(int slots) { cargoSlots = slots; return this; }
        public Builder battery(long energy) { batteryCapacity = energy; return this; }
        public Builder solar(long perSecond) { solarGeneration = perSecond; return this; }
        public Builder heat(int level) { heatProtection = level; return this; }
        public Builder radiation(int level) { radiationProtection = level; return this; }
        public Builder oxygen(long mb) { oxygenCapacity = mb; return this; }
        public Builder landingGear() { landingGear = true; return this; }
        public Builder crewedOnly() { crewedOnly = true; return this; }
        public Builder fuel(TagKey<Fluid> tag) { requiredFuel = tag; return this; }
        public Builder wear(int perLaunch, int perLanding) { wearPerLaunch = perLaunch; wearPerLanding = perLanding; return this; }
        public Builder launchEnergy(long energy) { launchEnergy = energy; return this; }
        public ComponentStats build() { return new ComponentStats(this); }
    }
}
