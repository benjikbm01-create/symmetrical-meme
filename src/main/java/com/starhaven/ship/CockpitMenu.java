package com.starhaven.ship;

import com.starhaven.machine.MenuSlots;
import com.starhaven.registry.ModItems;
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
import org.jetbrains.annotations.Nullable;

/**
 * The cockpit: navigation (drawn by the screen), a fuel slot that pours Fuel Canisters into the tank, and the cargo
 * hold. The client finds the shuttle by entity id ({@link #shipId()}) for navigation data.
 */
public class CockpitMenu extends AbstractContainerMenu {

    public static final int FUEL_SLOT = 0;

    private final Container fuelSlot = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            pourFuel();
        }
    };
    private final Container cargo;
    @Nullable private final SkylarkEntity ship;
    private final ContainerData data;

    /** Client constructor (data synced from the server menu). */
    public CockpitMenu(int id, Inventory inventory) {
        this(id, inventory, null, new SimpleContainer(SkylarkEntity.CARGO_SLOTS), new SimpleContainerData(3));
    }

    public CockpitMenu(int id, Inventory inventory, SkylarkEntity ship) {
        this(id, inventory, ship, ship.cargo(), new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> ship.fuel();
                    case 1 -> ship.getId();
                    case 2 -> ship.state().ordinal();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return 3; }
        });
    }

    private CockpitMenu(int id, Inventory inventory, @Nullable SkylarkEntity ship, Container cargo, ContainerData data) {
        super(ModMenus.COCKPIT, id);
        this.ship = ship;
        this.cargo = cargo;
        this.data = data;
        addSlot(new Slot(fuelSlot, 0, 152, 26) {
            @Override public boolean mayPlace(ItemStack stack) { return stack.is(ModItems.FUEL_CANISTER); }
        });
        for (int row = 0; row < 2; row++) {
            for (int col = 0; col < 9; col++) addSlot(new Slot(cargo, col + row * 9, 8 + col * 18, 128 + row * 18));
        }
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 180);
        addDataSlots(data);
    }

    /** Each canister adds 100 fuel while there is room; leftovers stay in the slot. */
    private void pourFuel() {
        if (ship == null) return;
        ItemStack stack = fuelSlot.getItem(0);
        while (!stack.isEmpty() && stack.is(ModItems.FUEL_CANISTER) && ship.fuel() + 100 <= SkylarkEntity.FUEL_CAPACITY) {
            ship.setFuel(ship.fuel() + 100);
            stack.shrink(1);
        }
    }

    public boolean isFor(SkylarkEntity entity) {
        return ship == entity;
    }

    public int fuel() {
        return data.get(0);
    }

    public int shipId() {
        return data.get(1);
    }

    public SkylarkEntity.State state() {
        return SkylarkEntity.State.values()[Math.max(0, Math.min(3, data.get(2)))];
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (!player.level().isClientSide()) clearContainer(player, fuelSlot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        int machine = 1 + SkylarkEntity.CARGO_SLOTS;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < machine) {
            if (!moveItemStackTo(stack, machine, slots.size(), true)) return ItemStack.EMPTY;
        } else if (stack.is(ModItems.FUEL_CANISTER)) {
            if (!moveItemStackTo(stack, 0, 1, false) && !moveItemStackTo(stack, 1, machine, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 1, machine, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return ship == null || (ship.isAlive() && (ship.hasPassenger(player) || player.distanceToSqr(ship) < 64));
    }
}
