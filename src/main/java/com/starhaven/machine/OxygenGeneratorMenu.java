package com.starhaven.machine;

import com.starhaven.registry.ModMenus;
import com.starhaven.survival.Oxygen;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class OxygenGeneratorMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;

    public OxygenGeneratorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(5));
    }

    public OxygenGeneratorMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(ModMenus.OXYGEN_GENERATOR, id);
        this.container = container;
        this.data = data;
        addSlot(new Slot(container, 0, 26, 48) {
            @Override public boolean mayPlace(ItemStack stack) { return Oxygen.capacity(stack) > 0; }
            @Override public int getMaxStackSize() { return 1; }
        });
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 108);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    public ItemStack tank() {
        return slots.get(0).getItem();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return MenuSlots.quickMove(this, this::moveItemStackTo, index, 1, s -> Oxygen.capacity(s) > 0 ? 0 : -1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
