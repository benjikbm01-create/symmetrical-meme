package com.starhaven.galaxy;

import com.starhaven.machine.MenuSlots;
import net.minecraft.server.level.ServerPlayer;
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

/**
 * Menu of the Deep-Space Observatory: two calibration-sample slots, and data: progress (per mille), seconds left,
 * status, grid generation, grid use, selected target (index + 1), and masks (bit = target index) of charted, calibrated
 * and started targets. Picking a target is a menu button (its index), re-validated on the server.
 */
public class ObservatoryMenu extends AbstractContainerMenu {

    public static final int DATA = 9;
    /** Slot positions (the screen draws their frames). */
    public static final int SLOT_X = 230, SLOT_Y = 50, INV_X = 57, INV_Y = 136;

    private final Container container;
    private final ContainerData data;
    @Nullable
    private final DeepSpaceObservatory observatory;

    /** Client side. */
    public ObservatoryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(DeepSpaceObservatory.SLOTS), new SimpleContainerData(DATA), null);
    }

    public ObservatoryMenu(int id, Inventory inventory, Container container, ContainerData data, @Nullable DeepSpaceObservatory observatory) {
        super(GalaxyContent.OBSERVATORY_MENU, id);
        this.container = container;
        this.data = data;
        this.observatory = observatory;
        for (int i = 0; i < DeepSpaceObservatory.SLOTS; i++) {
            addSlot(new Slot(container, i, SLOT_X + i * 20, SLOT_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return SurveyTargets.isSample(stack); }
            });
        }
        MenuSlots.playerInventory(this::addSlot, inventory, INV_X, INV_Y);
        addDataSlots(data);
    }

    public int data(int i) {
        return data.get(i);
    }

    /** The selected target, or null. */
    @Nullable
    public SurveyTarget selected() {
        return SurveyTargets.byIndex(data.get(5) - 1);
    }

    public boolean charted(int index) {
        return (data.get(6) & (1 << index)) != 0;
    }

    public boolean calibrated(int index) {
        return (data.get(7) & (1 << index)) != 0;
    }

    public boolean started(int index) {
        return (data.get(8) & (1 << index)) != 0;
    }

    /** The two sample slots' contents (client: as synced). */
    public ItemStack sample(int i) {
        return slots.get(i).getItem();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (observatory == null || !(player instanceof ServerPlayer sp)) return false;
        return observatory.select(sp, id);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int machine = DeepSpaceObservatory.SLOTS;
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!SurveyTargets.isSample(stack) || !moveItemStackTo(stack, 0, machine, false)) return ItemStack.EMPTY;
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
