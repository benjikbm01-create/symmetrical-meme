package com.starhaven.machine;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;
import java.util.function.ToIntFunction;

/** Shared menu helpers: player inventory layout and shift-click moving. */
public final class MenuSlots {

    private MenuSlots() {}

    public static void playerInventory(Consumer<Slot> add, Inventory inventory, int x, int y) {
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) add.accept(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
        }
        for (int col = 0; col < 9; col++) add.accept(new Slot(inventory, col, x + col * 18, y + 58));
    }

    /**
     * Shift-click: machine slots (0..machineSlots) go to the player; player stacks go to the machine slot chosen by
     * {@code target} (-1 = not accepted).
     */
    public static ItemStack quickMove(AbstractContainerMenu menu, Mover mover, int index, int machineSlots, ToIntFunction<ItemStack> target) {
        Slot slot = menu.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < machineSlots) {
            if (!mover.move(stack, machineSlots, menu.slots.size(), true)) return ItemStack.EMPTY;
        } else {
            int t = target.applyAsInt(stack);
            if (t < 0 || !mover.move(stack, t, t + 1, false)) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    /** The menu's protected {@code moveItemStackTo}, passed as {@code this::moveItemStackTo}. */
    @FunctionalInterface
    public interface Mover {
        boolean move(ItemStack stack, int from, int to, boolean reverse);
    }
}
