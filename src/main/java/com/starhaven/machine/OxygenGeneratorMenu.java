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
import org.jetbrains.annotations.Nullable;

public class OxygenGeneratorMenu extends AbstractContainerMenu {

    public static final int BUTTON_TOGGLE = 0;

    private final Container container;
    private final ContainerData data;
    @Nullable private final OxygenGeneratorBlockEntity generator;

    public OxygenGeneratorMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(2), new SimpleContainerData(15), null);
    }

    public OxygenGeneratorMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable OxygenGeneratorBlockEntity generator) {
        super(ModMenus.OXYGEN_GENERATOR, id);
        this.container = container;
        this.data = data;
        this.generator = generator;
        addSlot(new Slot(container, OxygenGeneratorBlockEntity.SLOT_WATER, 17, 30) {
            @Override public boolean mayPlace(ItemStack stack) { return OxygenGeneratorBlockEntity.acceptsWater(stack); }
        });
        addSlot(new Slot(container, OxygenGeneratorBlockEntity.SLOT_TANK, 17, 74) {
            @Override public boolean mayPlace(ItemStack stack) { return Oxygen.capacity(stack) > 0; }
            @Override public int getMaxStackSize() { return 1; }
        });
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 108);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    /** A value the block entity split into two 15-bit data slots. */
    public int wide(int low) {
        return data.get(low) | (data.get(low + 1) << 15);
    }

    public ItemStack tank() {
        return slots.get(1).getItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_TOGGLE && generator != null) {
            generator.toggle();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return MenuSlots.quickMove(this, this::moveItemStackTo, index, 2,
            s -> OxygenGeneratorBlockEntity.acceptsWater(s) ? 0 : Oxygen.capacity(s) > 0 ? 1 : -1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }
}
