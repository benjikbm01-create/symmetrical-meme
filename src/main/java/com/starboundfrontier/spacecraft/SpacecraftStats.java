package com.starboundfrontier.spacecraft;

import net.minecraft.world.Container;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Derived engineering numbers for one spacecraft: hull + installed components + current cargo.
 *
 * @param hull        the hull class (from the Ad Astra rocket tier)
 * @param dryMass     tonnes: hull (after structural modifiers) plus component masses
 * @param cargoMass   tonnes of cargo currently in the rocket's hold
 * @param fuelCapacity millibuckets of tankage
 * @param engine      the effective engine (stock engine if the slot is empty)
 * @param engineItem  the installed engine item, or AIR for the stock engine
 * @param transferMultiplier  product of all modules' transfer multipliers
 * @param aerobrakeMultiplier product of all modules' aerobrake multipliers
 */
public record SpacecraftStats(HullClass hull, double dryMass, double cargoMass, long fuelCapacity,
                              ComponentStats engine, Item engineItem,
                              double transferMultiplier, double aerobrakeMultiplier) {

    /** Tonnes per full stack of cargo. A full 8-slot hold therefore weighs 3.2 t. */
    public static final double TONNES_PER_STACK = 0.4;
    /** First cargo slot in Ad Astra's rocket inventory (0 and 1 are the fuel input/output slots). */
    public static final int FIRST_CARGO_SLOT = 2;

    public double totalMass() {
        return dryMass + cargoMass;
    }

    public static SpacecraftStats compute(int tier, SpacecraftLoadout loadout, double cargoMass) {
        HullClass hull = HullClass.forTier(tier);
        double hullMass = hull.dryMass();
        double componentMass = 0;
        long capacity = hull.baseTank();
        ComponentStats engine = ComponentStats.STOCK_ENGINE;
        double transfer = 1;
        double aerobrake = 1;

        ComponentStats engineStats = SpacecraftComponents.stats(loadout.engine());
        if (engineStats != null && engineStats.slot() == ComponentStats.Slot.ENGINE) {
            engine = engineStats;
            componentMass += engineStats.mass();
        }
        for (int i = 0; i < hull.moduleSlots(); i++) {
            ComponentStats module = SpacecraftComponents.stats(loadout.modules().get(i));
            if (module == null || module.slot() != ComponentStats.Slot.MODULE) continue;
            hullMass *= module.massMultiplier();
            componentMass += module.mass();
            capacity += module.fuelCapacity();
            transfer *= module.transferMultiplier();
            aerobrake *= module.aerobrakeMultiplier();
        }
        Item engineItem = engine == ComponentStats.STOCK_ENGINE ? Items.AIR : loadout.engine();
        return new SpacecraftStats(hull, Math.max(1.0, hullMass + componentMass), cargoMass, capacity, engine, engineItem,
            transfer, aerobrake);
    }

    /** Cargo mass from the rocket's hold, weighting each stack by how full it is. */
    public static double cargoMass(Container inventory) {
        double mass = 0;
        for (int i = FIRST_CARGO_SLOT; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) continue;
            mass += TONNES_PER_STACK * stack.getCount() / (double) stack.getMaxStackSize();
        }
        return mass;
    }
}
