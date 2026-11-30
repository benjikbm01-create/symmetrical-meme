package com.starboundfrontier.spacecraft;

import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import org.jetbrains.annotations.Nullable;

/**
 * Derived engineering numbers of one spacecraft: hull + installed components (degraded by condition) + cargo.
 * Pure and cheap to compute; callers recompute on demand instead of caching per tick.
 */
public record SpacecraftStats(
    HullType hull,
    double dryMass,
    double cargoMass,
    long fuelCapacity,
    int cargoSlots,
    long batteryCapacity,
    long solarGeneration,
    long oxygenCapacity,
    int heatProtection,
    int radiationProtection,
    boolean landingGear,
    boolean hasEngine,
    Item engineItem,
    double vacuumEfficiency,
    double atmosphericEfficiency,
    double ascentMultiplier,
    double liftCapacity,
    @Nullable TagKey<Fluid> requiredFuel,
    double transferMultiplier,
    double aerobrakeMultiplier,
    long launchEnergy,
    int engineCondition
) {

    /** Tonnes per full stack of cargo. */
    public static final double TONNES_PER_STACK = 0.4;
    /** First cargo slot in Ad Astra's rocket inventory (0 and 1 are the fuel input/output slots). */
    public static final int FIRST_CARGO_SLOT = 2;
    /** Below this condition (thousandths) a component starts losing performance. */
    public static final int DEGRADE_BELOW = 500;

    public double totalMass() {
        return dryMass + cargoMass;
    }

    /** Performance factor of a component at the given condition: 100 % down to 50 % condition, then down to 80 %. */
    public static double conditionFactor(int condition) {
        if (condition >= DEGRADE_BELOW) return 1.0;
        return 0.8 + 0.2 * condition / (double) DEGRADE_BELOW;
    }

    public static SpacecraftStats compute(int tier, SpacecraftLoadout loadout, double cargoMass) {
        return compute(HullType.forTier(tier), loadout, cargoMass);
    }

    public static SpacecraftStats compute(HullType hull, SpacecraftLoadout loadout, double cargoMass) {
        double hullMass = hull.dryMass();
        double componentMass = 0;
        long capacity = hull.baseTank();
        int cargo = hull.baseCargo();
        long battery = hull.baseBattery();
        long solar = 0;
        long oxygen = 0;
        int heat = 0;
        int radiation = 0;
        boolean gear = false;
        double transfer = 1;
        double aerobrake = 1;
        long launchEnergy = 0;

        ComponentStats engine = SpacecraftComponents.stats(loadout.engine());
        boolean hasEngine = engine != null && engine.category() == ComponentCategory.ENGINE;
        if (!hasEngine) engine = hull.hasStockEngine() ? ComponentStats.STOCK_ENGINE : null;
        int engineCondition = loadout.conditionOf(0);
        if (engine != null) componentMass += engine.mass();

        for (int slot = 1; slot < hull.bays().size(); slot++) {
            ComponentStats module = SpacecraftComponents.stats(loadout.get(slot));
            if (module == null || !hull.bays().get(slot).accepts(module)) continue;
            int condition = loadout.conditionOf(slot);
            hullMass *= module.massMultiplier();
            componentMass += module.mass();
            capacity += module.fuelCapacity();
            cargo += module.cargoSlots();
            battery += module.batteryCapacity();
            solar += module.solarGeneration();
            oxygen += condition > 0 ? module.oxygenCapacity() : 0;
            heat += condition > 0 ? module.heatProtection() : 0;
            radiation += module.radiationProtection();
            gear |= module.landingGear() && condition > 0;
            transfer *= module.transferMultiplier();
            launchEnergy += module.launchEnergy();
            if (module.aerobrakeMultiplier() != 1 && condition > 0) aerobrake *= module.aerobrakeMultiplier();
        }

        double factor = conditionFactor(engineCondition);
        boolean usable = engine != null && engineCondition > 0;
        return new SpacecraftStats(hull, Math.max(1.0, hullMass + componentMass), cargoMass, capacity, cargo, battery,
            solar, oxygen, heat, radiation, gear, usable,
            hasEngine ? loadout.engine() : Items.AIR,
            engine == null ? 1 : engine.vacuumEfficiency() * factor,
            engine == null ? 1 : engine.atmosphericEfficiency() * factor,
            engine == null ? 1 : engine.ascentMultiplier(),
            engine == null ? 0 : engine.liftCapacity(),
            engine == null ? null : engine.requiredFuel(),
            transfer, aerobrake, launchEnergy, engineCondition);
    }

    /** Mass this spacecraft's engine can lift off a surface with the given gravity (m/s^2). */
    public double liftAt(double gravity) {
        return gravity <= 0.01 ? Double.MAX_VALUE : liftCapacity * 9.807 / gravity;
    }

    /** Cargo mass of a container, weighting each stack by how full it is. Call when the hold changes, not per tick. */
    public static double cargoMass(Container inventory) {
        return cargoMass(inventory, FIRST_CARGO_SLOT);
    }

    public static double cargoMass(Container inventory, int firstSlot) {
        double mass = 0;
        for (int i = firstSlot; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            mass += TONNES_PER_STACK * stack.getCount() / (double) stack.getMaxStackSize();
        }
        return mass;
    }
}
