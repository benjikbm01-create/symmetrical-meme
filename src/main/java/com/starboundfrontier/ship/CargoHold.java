package com.starboundfrontier.ship;

import com.starboundfrontier.spacecraft.SpacecraftStats;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * A crewed spacecraft's hold. Physically sized for the largest possible configuration; the usable size is the ship's
 * current cargo capacity (menus snapshot it when opened, and the Shipyard refuses to remove cargo bays that still hold
 * items). The cached mass is recomputed only when contents change, never per tick.
 */
public final class CargoHold extends SimpleContainer {

    public static final int MAX_SLOTS = 54;

    private final Runnable onChange;
    private double mass;

    public CargoHold(Runnable onChange) {
        super(MAX_SLOTS);
        this.onChange = onChange;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        mass = SpacecraftStats.cargoMass(this, 0);
        onChange.run();
    }

    public double mass() {
        return mass;
    }

    public boolean emptyFrom(int slot) {
        for (int i = Math.max(0, slot); i < getContainerSize(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < MAX_SLOTS; i++) items.set(i, getItem(i));
        return ContainerHelper.saveAllItems(new CompoundTag(), items, registries);
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        for (int i = 0; i < MAX_SLOTS; i++) super.setItem(i, items.get(i));
        mass = SpacecraftStats.cargoMass(this, 0);
    }
}
