package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
 * Orbital Crystallizer: grows flawless Photonic Crystals from anorthosite. Crystals only grow without gravity, so it
 * works only aboard an orbital station — one of the reasons to build one.
 */
public class CrystallizerBlockEntity extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int POWER_PER_TICK = 30;
    public static final int TICKS = 160;

    public enum Status { IDLE, WORKING, NO_POWER, NOT_IN_ORBIT, OUTPUT_FULL }

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int progress;
    private Status status = Status.IDLE;
    private long gridGen, gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> TICKS;
                case 2 -> status.ordinal();
                case 3 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return ProcessMenu.DATA; }
    };

    public CrystallizerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRYSTALLIZER, pos, state);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.ANORTHOSITE);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        ItemStack out = items.get(1);
        if (!accepts(items.get(0))) {
            status = Status.IDLE;
            progress = 0;
        } else if (!Planets.isOrbit(level)) {
            status = Status.NOT_IN_ORBIT;
        } else if (!out.isEmpty() && (!out.is(ModItems.PHOTONIC_CRYSTAL) || out.getCount() >= out.getMaxStackSize())) {
            status = Status.OUTPUT_FULL;
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = Status.NO_POWER;
        } else {
            grid.draw(POWER_PER_TICK);
            status = Status.WORKING;
            if (++progress >= TICKS) {
                progress = 0;
                items.get(0).shrink(1);
                if (out.isEmpty()) items.set(1, new ItemStack(ModItems.PHOTONIC_CRYSTAL));
                else out.grow(1);
                ModSounds.play(level, pos, ModSounds.SCANNER_COMPLETE, 0.6f, 1.4f);
            }
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(status == Status.WORKING);
    }

    public Status status() {
        return status;
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.crystallizer." + status.name().toLowerCase())
            .withStyle(status == Status.WORKING ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.orbital_crystallizer");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ProcessMenu(ModMenus.CRYSTALLIZER, id, inventory, this, data, CrystallizerBlockEntity::accepts);
    }

    @Override public int getContainerSize() { return 2; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && accepts(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.DOWN ? new int[]{1} : new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 1; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getInt("Progress");
    }
}
