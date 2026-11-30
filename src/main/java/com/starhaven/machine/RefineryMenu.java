package com.starhaven.machine;

import com.starhaven.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class RefineryMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;

    public RefineryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(6));
    }

    public RefineryMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.REFINERY, id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, FuelRefineryBlockEntity.INPUT, 44, 44) {
            @Override public boolean mayPlace(ItemStack stack) { return FuelRefineryBlockEntity.isFeedstock(stack); }
        });
        addSlot(new Slot(container, FuelRefineryBlockEntity.OUTPUT, 116, 44) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
        });
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 108);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return MenuSlots.quickMove(this, this::moveItemStackTo, index, 2, (stack) -> FuelRefineryBlockEntity.isFeedstock(stack) ? 0 : -1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
