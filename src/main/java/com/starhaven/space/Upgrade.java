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
    /** Stage 4: water-jacketed crew section; needed in Jupiter's radiation belts, and halves crew dose in orbits. */
    RADIATION_SHIELDING(() -> ModItems.UPGRADE_RADIATION_SHIELDING, true, true),
    /** Stage 4: reinforced hull; needed to land on Venus. */
    PRESSURE_HULL(() -> ModItems.UPGRADE_PRESSURE_HULL, true, true),
    /** Stage 4: the long-range engine: needed for Jupiter and Saturn, and a quarter less fuel between planets. */
    DEEP_SPACE_DRIVE(() -> ModItems.UPGRADE_DEEP_SPACE_DRIVE, true, true),
    /** Stage 5: superconducting ion engine: every journey takes 45 % less time. */
    ION_DRIVE(() -> ModItems.UPGRADE_ION_DRIVE, true, true),
    /** Stage 5: the fold-field drive for the 40-light-year jump to Halcyon. Vessels only (the Wayfarer, the Odyssey). */
    INTERSTELLAR_DRIVE(() -> ModItems.UPGRADE_INTERSTELLAR_DRIVE, false, true);

    private final Supplier<Item> item;
    private final boolean shuttles, vessel;

    Upgrade(Supplier<Item> item, boolean shuttles, boolean vessel) {
        this.item = item;
        this.shuttles = shuttles;
        this.vessel = vessel;
    }

    public Item item() {
        return item.get();
    }

    public boolean fits(ShipClass ship) {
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
