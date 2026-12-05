package com.starhaven.wildlife;

import com.starhaven.machine.MenuSlots;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Stage 7F: the Galley's menu — four ingredient slots, the bowl, the dish, the player's inventory. */
public class GalleyMenu extends AbstractContainerMenu {

    private final Container container;
    private final ContainerData data;

    public GalleyMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(GalleyBlockEntity.SIZE), new SimpleContainerData(4));
    }

    public GalleyMenu(int id, Inventory inventory, Container container, ContainerData data) {
        super(WildlifeContent.GALLEY_MENU, id);
        this.container = container;
        this.data = data;
        for (int i = 0; i < GalleyBlockEntity.INPUTS; i++) addSlot(new Slot(container, i, 30 + (i % 2) * 18, 17 + (i / 2) * 18));
        addSlot(new Slot(container, GalleyBlockEntity.SLOT_BOWL, 70, 53) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GalleyBlockEntity.isBowl(stack);
            }
        });
        addSlot(new Slot(container, GalleyBlockEntity.SLOT_OUT, 124, 35) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 84);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machine = GalleyBlockEntity.SIZE;
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) return ItemStack.EMPTY;
        } else if (GalleyBlockEntity.isBowl(stack)) {
            if (!moveItemStackTo(stack, GalleyBlockEntity.SLOT_BOWL, GalleyBlockEntity.SLOT_BOWL + 1, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, GalleyBlockEntity.INPUTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
