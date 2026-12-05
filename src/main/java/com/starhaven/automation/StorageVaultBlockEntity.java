package com.starhaven.automation;

import com.starhaven.power.PowerGrid;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Storage Vault (Stage 7G): {@value #SLOTS} slots (two large chests) in one block, with a searchable screen and a
 * <b>Sort</b> button that merges part stacks and orders everything by kind — the sort runs on the vault's own index
 * computer, {@value #SORT_ENERGY} E from its grid each time. Storing and taking never need power: your items are never
 * locked away by a flat battery. Hoppers, Transfer Nodes and machines reach it from every side; its filter (when set)
 * decides what automation may put in (players may always put anything in). No remote access: you open it where it stands.
 */
public class StorageVaultBlockEntity extends AutoMachine {

    public static final int SLOTS = 108, FILTER_SLOTS = 9;
    public static final int SORT_ENERGY = 200;
    public static final String[] STATUSES = {"ready", "sorted", "no_power"};

    private final FilterList filter = new FilterList(FILTER_SLOTS, this::setChanged);
    private int statusTicks;

    public StorageVaultBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.STORAGE_VAULT_BE, pos, state, SLOTS);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "storage_vault"; }
    @Override public int power() { return SORT_ENERGY; }
    @Override protected int moreDataCount() { return 4; }

    @Override
    protected int moreData(int i) {
        return switch (i) {
            case 0 -> used();
            case 1 -> filter.deny() ? 1 : 0;
            case 2 -> filter.empty() ? 0 : 1;
            case 3 -> grid().canDraw(SORT_ENERGY) ? 1 : 0;
            default -> 0;
        };
    }

    public FilterList filter() {
        return filter;
    }

    /** Slots in use. */
    public int used() {
        int n = 0;
        for (ItemStack s : items) if (!s.isEmpty()) n++;
        return n;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (statusTicks > 0 && --statusTicks == 0) status = "ready";
    }

    /** Merges part stacks and orders everything by item id (then by name); returns false without power. */
    public boolean sort(PowerGrid grid) {
        if (!grid.canDraw(SORT_ENERGY)) {
            status = "no_power";
            statusTicks = 60;
            return false;
        }
        grid.draw(SORT_ENERGY);
        List<ItemStack> merged = new ArrayList<>();
        for (ItemStack s : items) {
            if (s.isEmpty()) continue;
            ItemStack left = s.copy();
            for (ItemStack m : merged) {
                if (left.isEmpty()) break;
                if (ItemStack.isSameItemSameComponents(m, left) && m.getCount() < m.getMaxStackSize()) {
                    int n = Math.min(left.getCount(), m.getMaxStackSize() - m.getCount());
                    m.grow(n);
                    left.shrink(n);
                }
            }
            if (!left.isEmpty()) merged.add(left);
        }
        merged.sort(Comparator.<ItemStack, String>comparing(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).toString())
            .thenComparing(s -> s.getHoverName().getString())
            .thenComparing(s -> -s.getCount()));
        for (int i = 0; i < SLOTS; i++) items.set(i, i < merged.size() ? merged.get(i) : ItemStack.EMPTY);
        status = "sorted";
        statusTicks = 60;
        setChanged();
        return true;
    }

    @Override
    public void button(ServerPlayer player, int id) {
        if (id == 1) sort(grid());
        if (id == 2) filter.setDeny(!filter.deny());
        if (id == 3) for (int i = 0; i < filter.getContainerSize(); i++) filter.setGhost(i, ItemStack.EMPTY);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return true; }

    /** Automation may only put in what the filter allows. */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side) {
        return filter.test(stack);
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.STORAGE_VAULT_MENU, id, inventory, AutomationContent.VAULT_SPEC, this, filter, data(), this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        filter.save(tag, "Filter", registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Filter")) filter.load(tag, "Filter", registries);
    }
}
