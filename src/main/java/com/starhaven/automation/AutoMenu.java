package com.starhaven.automation;

import com.starhaven.machine.MenuSlots;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of every Stage 7G machine: the machine's slots (0 … n−1), then its filter's "ghost" slots, then the player's
 * 36 slots, and the machine's data. Ghost slots never hold real items: clicking one with an item sets a copy of that
 * kind, clicking it empty-handed clears it — nothing is taken from or given to anyone (no duplication through filters).
 * Buttons are menu button ids, checked again on the server by the machine ({@link AutoMachine#button}).
 */
public class AutoMenu extends AbstractContainerMenu {

    /** What a machine's menu holds. {@code input} says which machine slots a player may put a stack into. */
    public record Spec(int machineSlots, int filterSlots, int dataCount, SlotRule input, int xpSlot) {
        public Spec(int machineSlots, int filterSlots, int dataCount, SlotRule input) {
            this(machineSlots, filterSlots, dataCount, input, -1);
        }
    }

    @FunctionalInterface
    public interface SlotRule {
        boolean accepts(int slot, ItemStack stack);
    }

    private final Spec spec;
    private final Container machine;
    private final Container filter;
    private final ContainerData data;
    @Nullable private final AutoMachine be;

    /** Client side: empty containers the server fills through the normal menu sync. */
    public AutoMenu(MenuType<?> type, int id, Inventory inventory, Spec spec) {
        this(type, id, inventory, spec, new SimpleContainer(spec.machineSlots()), new SimpleContainer(Math.max(1, spec.filterSlots())),
            new SimpleContainerData(AutoMachine.BASE_DATA + spec.dataCount()), null);
    }

    /** Server side. */
    public AutoMenu(MenuType<?> type, int id, Inventory inventory, Spec spec, Container machine, Container filter, ContainerData data,
                    @Nullable AutoMachine be) {
        super(type, id);
        this.spec = spec;
        this.machine = machine;
        this.filter = filter;
        this.data = data;
        this.be = be;
        for (int i = 0; i < spec.machineSlots(); i++) {
            final int slot = i;
            if (i == spec.xpSlot()) {
                addSlot(new Slot(machine, i, 0, 0) {
                    @Override public boolean mayPlace(ItemStack stack) { return false; }
                    @Override public void onTake(Player player, ItemStack stack) {
                        super.onTake(player, stack);
                        if (player instanceof ServerPlayer sp && machine instanceof InductionFurnaceBlockEntity f) f.payExperience(sp);
                    }
                });
            } else {
                addSlot(new Slot(machine, i, 0, 0) {
                    @Override public boolean mayPlace(ItemStack stack) { return spec.input().accepts(slot, stack); }
                });
            }
        }
        for (int i = 0; i < spec.filterSlots(); i++) addSlot(new GhostSlot(filter, i));
        MenuSlots.playerInventory(this::addSlot, inventory, 0, 0);
        addDataSlots(data);
        if (machine instanceof AutoMachine m) m.startOpen(inventory.player);
    }

    /** A filter slot: shows an example item; clicks set or clear it without moving any item. */
    public static class GhostSlot extends Slot {
        public GhostSlot(Container container, int index) {
            super(container, index, 0, 0);
        }

        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return false; }
    }

    public Spec spec() {
        return spec;
    }

    public int data(int i) {
        return data.get(i);
    }

    /** Machine-specific data (after the common block). */
    public int more(int i) {
        return data.get(AutoMachine.BASE_DATA + i);
    }

    public int machineSlots() {
        return spec.machineSlots();
    }

    public int filterStart() {
        return spec.machineSlots();
    }

    public int playerStart() {
        return spec.machineSlots() + spec.filterSlots();
    }

    public Container filter() {
        return filter;
    }

    @Override
    public void clicked(int slotId, int button, ClickType type, Player player) {
        if (slotId >= filterStart() && slotId < playerStart()) {
            if (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE || type == ClickType.SWAP || type == ClickType.CLONE) {
                ItemStack carried = getCarried();
                if (filter instanceof FilterList f) f.setGhost(slotId - filterStart(), carried);
                else filter.setItem(slotId - filterStart(), carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
            }
            return;
        }
        super.clicked(slotId, button, type, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(slot instanceof GhostSlot) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return !(slot instanceof GhostSlot) && super.canDragTo(slot);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (be != null && player instanceof ServerPlayer sp && be.stillValid(player)) {
            be.button(sp, id);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot instanceof GhostSlot || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        int n = machineSlots();
        if (index < n) {
            if (!moveItemStackTo(stack, playerStart(), slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // into the first machine slots that accept it (stacking first, as vanilla does)
            boolean moved = false;
            int from = -1;
            for (int i = 0; i < n; i++) {
                if (spec.input().accepts(i, stack)) {
                    if (from < 0) from = i;
                } else if (from >= 0) {
                    moved |= moveItemStackTo(stack, from, i, false);
                    from = -1;
                }
            }
            if (from >= 0) moved |= moveItemStackTo(stack, from, n, false);
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == copy.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return copy;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (machine instanceof AutoMachine m) m.stopOpen(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return machine.stillValid(player);
    }
}
