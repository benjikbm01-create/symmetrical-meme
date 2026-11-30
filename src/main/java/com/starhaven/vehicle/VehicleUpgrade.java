package com.starhaven.vehicle;

import com.starhaven.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Upgrades for the planetary vehicles. Each one changes how the vehicle is used, not just a number on a screen.
 * Installed at a Garage Console (three slots per vehicle).
 */
public enum VehicleUpgrade {
    // Pathfinder Rover
    ROVER_BATTERY_CELL(() -> ModItems.ROVER_BATTERY_CELL, true),   // +50 % battery: longer expeditions
    ROVER_CARGO_RACK(() -> ModItems.ROVER_CARGO_RACK, true),       // +9 cargo slots
    TORQUE_MOTORS(() -> ModItems.TORQUE_MOTORS, true),             // +30 % top speed, climbs 1.5-block steps
    ROVER_FLOODLIGHTS(() -> ModItems.ROVER_FLOODLIGHTS, true),     // headlights light the dark for the driver
    SCANNER_MAST(() -> ModItems.SCANNER_MAST, true),               // pings the nearest ore or ice while you drive
    // Strider Exosuit
    DRILL_ARM(() -> ModItems.DRILL_ARM, false),                    // mines 5x faster, +3 reach, ore goes into storage
    JUMP_JETS(() -> ModItems.JUMP_JETS, false),                    // hold jump in the air to fly up cliffs
    STORAGE_PODS(() -> ModItems.STORAGE_PODS, false),              // +9 storage slots
    THERMAL_PLATING(() -> ModItems.THERMAL_PLATING, false),        // no extra heating draw in the cold
    EXOSUIT_BATTERY(() -> ModItems.EXOSUIT_BATTERY, false);        // +50 % battery

    private final Supplier<Item> item;
    public final boolean rover;

    VehicleUpgrade(Supplier<Item> item, boolean rover) {
        this.item = item;
        this.rover = rover;
    }

    public Item item() {
        return item.get();
    }

    public String id() {
        return name().toLowerCase();
    }

    public Component effect() {
        return Component.translatable("vehicle_upgrade.starhaven." + id());
    }

    @Nullable
    public static VehicleUpgrade of(ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (VehicleUpgrade u : values()) if (stack.is(u.item())) return u;
        return null;
    }
}
