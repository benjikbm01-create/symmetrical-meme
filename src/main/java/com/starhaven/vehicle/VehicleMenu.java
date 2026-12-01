package com.starhaven.vehicle;

import com.starhaven.discovery.Discoveries;
import com.starhaven.machine.MenuSlots;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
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
 * The vehicle screen: battery and charging, headlights, the cargo hold, and the three upgrade slots (installed and
 * removed only at a Garage Console). Opened with the inventory key while seated, by sneak-right-clicking the vehicle,
 * or from a Garage Console.
 */
public class VehicleMenu extends AbstractContainerMenu {

    public static final int DATA = 6;
    public static final int FLAG_CHARGING = 1, FLAG_LIGHTS = 2, FLAG_GARAGE = 4, FLAG_PACKABLE = 8, FLAG_AIR = 16;
    public static final int BUTTON_LIGHTS = 0, BUTTON_RECOVER = 1, BUTTON_PACK = 2;
    public static final int CARGO_X = 8, CARGO_Y = 106, UPGRADE_X = 128, UPGRADE_Y = 80, INV_Y = 172;

    @Nullable
    private final VehicleEntity vehicle;
    private final ContainerData data;

    /** Client side. */
    public VehicleMenu(int id, Inventory inventory) {
        this(id, inventory, null, new SimpleContainer(VehicleEntity.MAX_CARGO), new SimpleContainer(VehicleEntity.UPGRADE_SLOTS),
            new SimpleContainerData(DATA));
    }

    /** Server side. */
    public VehicleMenu(int id, Inventory inventory, VehicleEntity vehicle, boolean garage) {
        this(id, inventory, vehicle, vehicle.cargo(), vehicle.upgrades(), new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> vehicle.energy() / 10;
                    case 1 -> vehicle.capacity() / 10;
                    case 2 -> (vehicle.charging() ? FLAG_CHARGING : 0) | (vehicle.headlights() ? FLAG_LIGHTS : 0)
                        | (garage ? FLAG_GARAGE : 0) | (garage && packable(inventory.player) ? FLAG_PACKABLE : 0)
                        | (vehicle.lifeSupport() ? FLAG_AIR : 0);
                    case 3 -> vehicle.cargoSlots();
                    case 4 -> vehicle.kind();
                    default -> 0;
                };
            }
            @Override public void set(int i, int v) {}
            @Override public int getCount() { return DATA; }
        });
    }

    private static boolean packable(Player player) {
        return Discoveries.knows(player, com.starhaven.science.Research.VEHICLE_LOGISTICS.id());
    }

    private VehicleMenu(int id, Inventory inventory, @Nullable VehicleEntity vehicle, Container cargo, Container upgrades, ContainerData data) {
        super(ModMenus.VEHICLE, id);
        this.vehicle = vehicle;
        this.data = data;
        for (int i = 0; i < VehicleEntity.UPGRADE_SLOTS; i++) {
            addSlot(new Slot(upgrades, i, UPGRADE_X + i * 20, UPGRADE_Y) {
                @Override public boolean mayPlace(ItemStack stack) {
                    VehicleUpgrade u = VehicleUpgrade.of(stack);
                    if (!garage() || u == null || u.kind != kind()) return false;
                    for (int k = 0; k < VehicleEntity.UPGRADE_SLOTS; k++) {
                        if (k != getContainerSlot() && VehicleUpgrade.of(upgrades.getItem(k)) == u) return false;
                    }
                    return true;
                }
                @Override public boolean mayPickup(Player player) {
                    if (!garage()) return false;
                    VehicleUpgrade u = VehicleUpgrade.of(getItem());
                    if (u == VehicleUpgrade.ROVER_CARGO_RACK || u == VehicleUpgrade.STORAGE_PODS) {
                        for (int k = 18; k < VehicleEntity.MAX_CARGO; k++) if (!cargo.getItem(k).isEmpty()) return false;
                    }
                    return true;
                }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int i = 0; i < VehicleEntity.MAX_CARGO; i++) {
            int slot = i;
            addSlot(new Slot(cargo, i, CARGO_X + (i % 9) * 18, CARGO_Y + (i / 9) * 18) {
                @Override public boolean isActive() { return slot < cargoSlots(); }
                @Override public boolean mayPlace(ItemStack stack) { return slot < cargoSlots() && !(stack.getItem() instanceof PackedVehicleItem); }
            });
        }
        MenuSlots.playerInventory(this::addSlot, inventory, 8, INV_Y);
        addDataSlots(data);
    }

    public int energy() { return data.get(0) * 10; }
    public int capacity() { return Math.max(1, data.get(1) * 10); }
    public int flags() { return data.get(2); }
    public boolean garage() { return (flags() & FLAG_GARAGE) != 0; }
    public int cargoSlots() { return data.get(3); }
    public int kind() { return data.get(4); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (vehicle == null || !(player instanceof ServerPlayer sp)) return false;
        switch (id) {
            case BUTTON_LIGHTS -> vehicle.toggleHeadlights();
            case BUTTON_RECOVER -> vehicle.recover(sp);
            case BUTTON_PACK -> {
                if (!garage() || !packable(player)) return false;
                if (!vehicle.getPassengers().isEmpty()) {
                    sp.displayClientMessage(Component.translatable("message.starhaven.pack_occupied").withStyle(ChatFormatting.GOLD), true);
                    return false;
                }
                ItemStack crate = PackedVehicleItem.pack(vehicle, vehicle.kind() == 0 ? ModItems.PACKED_ROVER : vehicle.kind() == 2 ? ModItems.PACKED_SUBMERSIBLE : ModItems.PACKED_EXOSUIT);
                vehicle.discard();
                if (!sp.getInventory().add(crate)) sp.drop(crate, false);
                sp.displayClientMessage(Component.translatable("message.starhaven.vehicle_packed").withStyle(ChatFormatting.GREEN), false);
                com.starhaven.guide.Hints.show(sp, "vehicle_transport");
                sp.closeContainer();
            }
            default -> { return false; }
        }
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        int machine = VehicleEntity.UPGRADE_SLOTS + VehicleEntity.MAX_CARGO;
        return MenuSlots.quickMove(this, this::moveItemStackTo, index, machine,
            stack -> VehicleUpgrade.of(stack) != null && garage() ? 0 : VehicleEntity.UPGRADE_SLOTS);
    }

    @Override
    public boolean stillValid(Player player) {
        return vehicle == null || vehicle.isAlive() && player.distanceToSqr(vehicle) < 100;
    }
}
