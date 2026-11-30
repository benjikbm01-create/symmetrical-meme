package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Shared base of the Stage 3 machines that show in {@link ProcessMenu}: one input slot (slot 0), an optional output
 * slot (slot 1), progress, a status shown in plain words, grid figures and one machine-specific number ("extra").
 */
public abstract class ProcessMachine extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    protected final NonNullList<ItemStack> items;
    protected int progress;
    protected String status = "idle";
    protected long gridGen, gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> total();
                case 2 -> statusIndex();
                case 3 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                case 5 -> extra();
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return ProcessMenu.DATA; }
    };

    protected ProcessMachine(BlockEntityType<?> type, BlockPos pos, BlockState state, int slots) {
        super(type, pos, state);
        this.items = NonNullList.withSize(slots, ItemStack.EMPTY);
    }

    /** Status keys in order (index sent to the screen); the first is "idle". */
    public abstract String[] statuses();

    protected abstract int total();

    protected abstract int extra();

    protected abstract MenuType<ProcessMenu> menuType();

    protected abstract boolean acceptsInput(ItemStack stack);

    protected abstract String key();

    protected boolean working() {
        return status.equals("working");
    }

    private int statusIndex() {
        String[] all = statuses();
        for (int i = 0; i < all.length; i++) if (all[i].equals(status)) return i;
        return 0;
    }

    protected void record(PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven." + key() + "." + status, extra())
            .withStyle(working() ? ChatFormatting.GREEN : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven." + key());
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ProcessMenu(menuType(), id, inventory, this, data, this::acceptsInput);
    }

    @Override public int getContainerSize() { return items.size(); }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == 0 && acceptsInput(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return items.size() > 1 && side == Direction.DOWN ? new int[]{1} : new int[]{0}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return canPlaceItem(slot, stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == 1 || items.size() == 1; }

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
