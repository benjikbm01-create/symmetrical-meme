package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Turns feedstock into rocket fuel: coal or charcoal on Earth, lunar ice crystals on the Moon. Needs 20 E/t while it
 * works. Every item gives 50 fuel; every 100 fuel fills one Fuel Canister. Hoppers feed the input from the top and
 * sides and take canisters from the bottom.
 */
public class FuelRefineryBlockEntity extends PoweredBlockEntity implements WorldlyContainer, MenuProvider {

    public static final int INPUT = 0;
    public static final int OUTPUT = 1;
    public static final int POWER_PER_TICK = 20;
    public static final int TICKS_PER_ITEM = 80;
    public static final int FUEL_PER_ITEM = 50;
    public static final int FUEL_PER_CANISTER = 100;

    public enum Status { IDLE, WORKING, NO_INPUT, NO_POWER, OUTPUT_FULL }

    private final NonNullList<ItemStack> items = NonNullList.withSize(2, ItemStack.EMPTY);
    private int progress;
    private int buffer;
    private Status status = Status.NO_INPUT;
    private long gridGen;
    private long gridUse;

    private final ContainerData data = new ContainerData() {
        @Override public int get(int i) {
            return switch (i) {
                case 0 -> progress;
                case 1 -> TICKS_PER_ITEM;
                case 2 -> status.ordinal();
                case 3 -> buffer;
                case 4 -> (int) Math.min(Short.MAX_VALUE, gridGen);
                case 5 -> (int) Math.min(Short.MAX_VALUE, gridUse);
                default -> 0;
            };
        }
        @Override public void set(int i, int v) {}
        @Override public int getCount() { return 6; }
    };

    public FuelRefineryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_REFINERY, pos, state);
    }

    public static boolean isFeedstock(ItemStack stack) {
        return stack.is(Items.COAL) || stack.is(Items.CHARCOAL) || stack.is(ModItems.LUNAR_ICE_CRYSTAL);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        // A Fuel Storage Tank touching the refinery is filled directly.
        if (buffer > 0) {
            for (Direction d : Direction.values()) {
                if (buffer <= 0) break;
                if (level.getBlockEntity(pos.relative(d)) instanceof FuelTankBlockEntity tank) buffer -= tank.add(buffer);
            }
        }
        // Bottle up finished fuel first.
        while (buffer >= FUEL_PER_CANISTER && canOutput()) {
            buffer -= FUEL_PER_CANISTER;
            ItemStack out = items.get(OUTPUT);
            if (out.isEmpty()) items.set(OUTPUT, new ItemStack(ModItems.FUEL_CANISTER));
            else out.grow(1);
            setChanged();
        }
        if (buffer >= FUEL_PER_CANISTER) {
            status = Status.OUTPUT_FULL;
        } else if (!isFeedstock(items.get(INPUT))) {
            status = progress > 0 ? Status.NO_INPUT : Status.NO_INPUT;
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = Status.NO_POWER;
        } else {
            grid.draw(POWER_PER_TICK);
            status = Status.WORKING;
            if (++progress >= TICKS_PER_ITEM) {
                progress = 0;
                items.get(INPUT).shrink(1);
                buffer += FUEL_PER_ITEM;
                level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.5f, 0.8f);
            }
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(status == Status.WORKING);
    }

    private boolean canOutput() {
        ItemStack out = items.get(OUTPUT);
        return out.isEmpty() || (out.is(ModItems.FUEL_CANISTER) && out.getCount() < out.getMaxStackSize());
    }

    public Status status() {
        return status;
    }

    public int buffer() {
        return buffer;
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.refinery." + status.name().toLowerCase())
            .withStyle(status == Status.WORKING ? ChatFormatting.GREEN : ChatFormatting.GOLD);
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.starhaven.fuel_refinery");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new RefineryMenu(id, inventory, this, data);
    }

    // ------------------------------------------------------------------ container

    @Override public int getContainerSize() { return 2; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }
    @Override public ItemStack removeItem(int slot, int amount) { ItemStack s = ContainerHelper.removeItem(items, slot, amount); setChanged(); return s; }
    @Override public ItemStack removeItemNoUpdate(int slot) { return ContainerHelper.takeItem(items, slot); }
    @Override public void setItem(int slot, ItemStack stack) { items.set(slot, stack); setChanged(); }
    @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) < 64; }
    @Override public void clearContent() { items.clear(); }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return slot == INPUT && isFeedstock(stack); }
    @Override public int[] getSlotsForFace(Direction side) { return side == Direction.DOWN ? new int[]{OUTPUT} : new int[]{INPUT}; }
    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) { return slot == INPUT && isFeedstock(stack); }
    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side) { return slot == OUTPUT; }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putInt("Progress", progress);
        tag.putInt("Buffer", buffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        ContainerHelper.loadAllItems(tag, items, registries);
        progress = tag.getInt("Progress");
        buffer = tag.getInt("Buffer");
    }
}
