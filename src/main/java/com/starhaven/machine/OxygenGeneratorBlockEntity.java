package com.starhaven.machine;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Splits oxygen out of the surroundings with electricity (10 E/t). Inside a habitat it fills the habitat's air reserve
 * (2 units a tick); an Oxygen Tank placed in its slot is refilled too (anywhere, even outdoors on the Moon).
 */
public class OxygenGeneratorBlockEntity extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int POWER_PER_TICK = 10;
    public static final int OXYGEN_PER_TICK = 2;
    public static final int TANK_FILL_PER_TICK = 20;

    public enum Status { RUNNING, NO_POWER, FULL, NOT_IN_HABITAT, IDLE }

    private final NonNullList<ItemStack> items = NonNullList.withSize(1, ItemStack.EMPTY);
    private Status status = Status.IDLE;
    private int habitatOxygen;
    private int habitatCapacity;
    private long gridGen;
    private long gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> status.ordinal();
                case 1 -> Math.min(Short.MAX_VALUE, habitatOxygen);
                case 2 -> Math.min(Short.MAX_VALUE, habitatCapacity);
                case 3 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 5; }
    };

    public OxygenGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OXYGEN_GENERATOR, pos, state);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        HabitatManager habitats = HabitatManager.get(level);
        HabitatModule module = habitats.interiorAt(pos);
        boolean habitatWants = false;
        if (module != null) {
            var habitat = habitats.habitat(module);
            habitatOxygen = habitats.oxygen(habitat);
            habitatCapacity = habitats.airCapacity(habitat);
            habitatWants = habitatOxygen < habitatCapacity;
        } else {
            habitatOxygen = 0;
            habitatCapacity = 0;
        }
        ItemStack tank = items.get(0);
        boolean tankWants = Oxygen.capacity(tank) > 0 && Oxygen.stored(tank) < Oxygen.capacity(tank);
        if (!habitatWants && !tankWants) {
            status = module == null && tank.isEmpty() ? Status.NOT_IN_HABITAT : Status.FULL;
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = Status.NO_POWER;
        } else {
            grid.draw(POWER_PER_TICK);
            status = Status.RUNNING;
            if (habitatWants) habitats.addOxygen(pos, OXYGEN_PER_TICK);
            if (tankWants) {
                Oxygen.setStored(tank, Oxygen.stored(tank) + TANK_FILL_PER_TICK);
                setChanged();
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(status == Status.RUNNING);
    }

    public Status status() {
        return status;
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.oxygen." + status.name().toLowerCase())
            .withStyle(status == Status.RUNNING || status == Status.FULL ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.oxygen_generator");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new OxygenGeneratorMenu(id, inventory, this, data);
    }

    @Override public int getContainerSize() { return 1; }
    @Override public boolean isEmpty() { return items.get(0).isEmpty(); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public int getMaxStackSize() { return 1; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return Oxygen.capacity(stack) > 0; }
    @Override public int[] getSlotsForFace(net.minecraft.core.Direction side) { return new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable net.minecraft.core.Direction side) { return Oxygen.capacity(stack) > 0; }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, net.minecraft.core.Direction side) { return Oxygen.stored(stack) >= Oxygen.capacity(stack); }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
    }
}
