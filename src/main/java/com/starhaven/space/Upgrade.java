package com.starhaven.space;

import com.starhaven.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** Spacecraft upgrade modules, installed at a Shipyard Console. One of each kind per ship. */
public enum Upgrade {
    FUEL_POD(() -> ModItems.UPGRADE_FUEL_POD, true, true),
    EFFICIENT_ENGINE(() -> ModItems.UPGRADE_EFFICIENT_ENGINE, true, true),
    CARGO_POD(() -> ModItems.UPGRADE_CARGO_POD, true, false),
    HEAT_SHIELD(() -> ModItems.UPGRADE_HEAT_SHIELD, true, true),
    BATTERY_PACK(() -> ModItems.UPGRADE_BATTERY_PACK, false, true),
    /** Stage 4: +50 % breathing-air reservoir. */
    OXYGEN_TANKS(() -> ModItems.UPGRADE_OXYGEN_TANKS, true, true),
    /** Stage 4: reflective ceramic tiles; needed to approach Mercury and Venus. */
    THERMAL_SHIELDING(() -> ModItems.UPGRADE_THERMAL_SHIELDING, true, true),
    /**
     * Stage 4: a water-jacketed crew section for Jupiter's radiation belts. Retired with radiation (DECISIONS 111): it
     * fits no ship any more and does nothing; one already installed can be taken out and salvaged. Kept (never removed
     * or reordered) so old ships load.
     */
    RADIATION_SHIELDING(() -> ModItems.UPGRADE_RADIATION_SHIELDING, false, false),
    /** Stage 4: reinforced hull; needed to land on Venus. */
    PRESSURE_HULL(() -> ModItems.UPGRADE_PRESSURE_HULL, true, true),
    /** Stage 4: the long-range engine: needed for Jupiter and Saturn, and a quarter less fuel between planets. */
    DEEP_SPACE_DRIVE(() -> ModItems.UPGRADE_DEEP_SPACE_DRIVE, true, true),
    /** Stage 5: superconducting ion engine: every journey takes 45 % less time. */
    ION_DRIVE(() -> ModItems.UPGRADE_ION_DRIVE, true, true),
    /** Stage 5: the fold-field drive for the 40-light-year jump to Halcyon. Vessels only (the Wayfarer, the Odyssey). */
    INTERSTELLAR_DRIVE(() -> ModItems.UPGRADE_INTERSTELLAR_DRIVE, false, true),
    /**
     * Stage 6D: a fusion torch for the cruise between planets (cruise time ×0.35) that needs ignition fuel and draws a
     * containment charge from the battery (the Condor, without a battery, pays it as fuel). Wayfarer, Condor and
     * Odyssey only: the Skylark and the Kestrel have no room for the reactor. See {@code propulsion.Propulsion}.
     */
    FUSION_DRIVE(() -> com.starhaven.propulsion.PropulsionContent.UPGRADE_FUSION_DRIVE, true, true,
        ShipClass.WAYFARER, ShipClass.CONDOR, ShipClass.ODYSSEY),
    /**
     * Stage 6D: the Fold Drive Mk II (advanced interstellar drive), rebuilt from an Interstellar Drive with Elysian
     * materials: between stars ×0.65 time and ×0.3 fuel, for a fold charge from the battery. Vessels only.
     */
    FOLD_DRIVE(() -> com.starhaven.propulsion.PropulsionContent.UPGRADE_FOLD_DRIVE, false, true),
    /**
     * Stage 6I: the Fuel Recycler from the Advanced Propulsion Lab: recovers unburnt propellant, every journey takes
     * 15 % less fuel. Any craft. See {@code infra.Projects}.
     */
    FUEL_RECYCLER(() -> com.starhaven.infra.InfraItems.UPGRADE_FUEL_RECYCLER, true, true);

    private final Supplier<Item> item;
    private final boolean shuttles, vessel;
    /** Stage 6D: when set, exactly these classes take the module (otherwise: by shuttle / vessel). */
    private final java.util.Set<ShipClass> only;

    Upgrade(Supplier<Item> item, boolean shuttles, boolean vessel, ShipClass... only) {
        this.item = item;
        this.shuttles = shuttles;
        this.vessel = vessel;
        this.only = only.length == 0 ? null : java.util.Set.of(only);
    }

    public Item item() {
        return item.get();
    }

    /** Retired with radiation: no ship takes it, and it has no effect where it is still installed. */
    public boolean retired() {
        return this == RADIATION_SHIELDING;
    }

    public boolean fits(ShipClass ship) {
        if (retired()) return false;
        if (only != null) return only.contains(ship);
        return ship.vessel() ? vessel : shuttles;
    }

    public String id() {
        return name().toLowerCase();
    }

    /** The concrete benefit, e.g. "+50% fuel capacity". */
    public Component effect() {
        return Component.translatable("upgrade.starhaven." + id() + ".effect");
    }

    public static Upgrade of(ItemStack stack) {
        for (Upgrade u : values()) if (!stack.isEmpty() && stack.is(u.item())) return u;
        return null;
    }
}
