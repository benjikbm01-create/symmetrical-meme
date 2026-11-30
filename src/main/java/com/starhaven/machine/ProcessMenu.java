package com.starhaven.machine;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.Predicate;

/**
 * Menu of a powered one-input machine (Research Station, Orbital Crystallizer): an input slot, an optional output
 * slot, and data: progress, total, status, grid generation, grid use, extra (machine specific).
 */
public class ProcessMenu extends AbstractContainerMenu {

    public static final int DATA = 6;

    private final Container container;
    private final ContainerData data;
    private final int machineSlots;
    private final Predicate<ItemStack> accepts;

    public ProcessMenu(MenuType<?> type, int id, Inventory inventory, int machineSlots, Predicate<ItemStack> accepts) {
        this(type, id, inventory, new SimpleContainer(machineSlots), new SimpleContainerData(DATA), accepts);
    }

    public ProcessMenu(MenuType<?> type, int id, Inventory inventory, Container container, ContainerData data, Predicate<ItemStack> accepts) {
        super(type, id);
        this.container = container;
        this.data = data;
        this.machineSlots = container.getContainerSize();
        this.accepts = accepts;
        addSlot(new Slot(container, 0, 44, 44) {
            @Override public boolean mayPlace(ItemStack stack) { return accepts.test(stack); }
        });
        if (machineSlots > 1) {
            addSlot(new Slot(container, 1, 116, 44) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 108);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    public ItemStack input() {
        return slots.get(0).getItem();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return MenuSlots.quickMove(this, this::moveItemStackTo, index, machineSlots, stack -> accepts.test(stack) ? 0 : -1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
