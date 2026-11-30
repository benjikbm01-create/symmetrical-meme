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
    BATTERY_PACK(() -> ModItems.UPGRADE_BATTERY_PACK, false, true);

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
        return ship == ShipClass.WAYFARER ? vessel : shuttles;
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
