package com.starhaven.ship;

import com.starhaven.machine.MenuSlots;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.space.Upgrade;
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
 * The shuttle's cockpit/cargo screen: a fuel slot (canisters are poured in at once), the cargo hold (as many slots as
 * the shuttle has), hull condition and installed upgrades. Navigation opens from a button.
 */
public class CockpitMenu extends AbstractContainerMenu {

    public static final int FUEL_SLOT = 0;
    /**
     * Synced values. Vanilla sends menu data as 16-bit shorts, so the ship's entity id travels in two halves (index 1:
     * low 16 bits, index 7: high bits): on a server that has run a while entity ids pass 32767, and a truncated id made
     * the cockpit look up the wrong entity and say "sit in the pilot seat" to someone sitting in it.
     */
    public static final int DATA = 8;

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
        this(id, inventory, null, new SimpleContainer(SkylarkEntity.CARGO_SLOTS), new SimpleContainerData(DATA));
    }

    public CockpitMenu(int id, Inventory inventory, SkylarkEntity ship) {
        this(id, inventory, ship, ship.cargo(), new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> ship.fuel();
                    case 1 -> ship.getId() & 0xFFFF;
                    case 2 -> ship.state().ordinal();
                    case 3 -> ship.stats().fuelCapacity();
                    case 4 -> ship.condition();
                    case 5 -> ship.stats().cargoSlots();
                    case 6 -> {
                        int mask = 0;
                        for (Upgrade u : ship.stats().upgrades()) mask |= 1 << u.ordinal();
                        yield mask;
                    }
                    case 7 -> ship.getId() >>> 16;
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return DATA; }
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
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 9; col++) {
                int index = col + row * 9;
                addSlot(new Slot(cargo, index, 8 + col * 18, 128 + row * 18) {
                    @Override public boolean isActive() { return index < cargoSlots(); }
                    @Override public boolean mayPlace(ItemStack stack) { return index < cargoSlots(); }
                });
            }
        }
        MenuSlots.playerInventory(this::addSlot, inventory, 8, 214);
        addDataSlots(data);
    }

    /** Each canister adds 100 fuel while there is room; leftovers stay in the slot. */
    private void pourFuel() {
        if (ship == null) return;
        ItemStack stack = fuelSlot.getItem(0);
        int poured = 0;
        while (!stack.isEmpty() && stack.is(ModItems.FUEL_CANISTER) && ship.fuel() + 100 <= ship.stats().fuelCapacity()) {
            ship.setFuel(ship.fuel() + 100);
            stack.shrink(1);
            poured++;
        }
        if (poured > 0) com.starhaven.registry.ModSounds.play(ship.level(), ship.blockPosition(), com.starhaven.registry.ModSounds.REFUEL, 0.8f, 1f);
    }

    public boolean isFor(SkylarkEntity entity) {
        return ship == entity;
    }

    public int fuel() {
        return data.get(0);
    }

    public int shipId() {
        return (data.get(1) & 0xFFFF) | (data.get(7) << 16);
    }

    public SkylarkEntity.State state() {
        return SkylarkEntity.State.values()[Math.max(0, Math.min(SkylarkEntity.State.values().length - 1, data.get(2)))];
    }

    public int fuelCapacity() {
        return Math.max(1, data.get(3));
    }

    public int condition() {
        return data.get(4);
    }

    public int cargoSlots() {
        return data.get(5);
    }

    public boolean hasUpgrade(Upgrade u) {
        return (data.get(6) & (1 << u.ordinal())) != 0;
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
