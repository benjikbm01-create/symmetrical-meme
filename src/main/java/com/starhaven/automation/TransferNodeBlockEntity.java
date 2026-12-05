package com.starhaven.automation;

import com.starhaven.power.PowerGrid;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Transfer Node (Stage 7G): every {@value #PERIOD} ticks it moves up to {@value #BATCH} items that pass its filter from
 * the inventory behind it to the inventory in front of it, as one transaction (an item is in one place or the other,
 * never both), for {@value #BATCH_ENERGY} E per batch that moved something. It holds nothing itself, so breaking it
 * mid-move can neither lose nor copy anything. Neighbours only; nothing remote.
 */
public class TransferNodeBlockEntity extends AutoMachine {

    public static final int PERIOD = 8, BATCH = 4, BATCH_ENERGY = 8;
    public static final int FILTER_SLOTS = 9;
    public static final String[] STATUSES = {"off", "working", "waiting", "no_source", "no_target", "no_power"};

    private final FilterList filter = new FilterList(FILTER_SLOTS, this::setChanged);
    private long moved;

    public TransferNodeBlockEntity(BlockPos pos, BlockState state) {
        super(AutomationContent.TRANSFER_NODE_BE, pos, state, 0);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override public String key() { return "transfer_node"; }
    @Override public int power() { return BATCH_ENERGY / PERIOD; }
    @Override protected int moreDataCount() { return 3; }

    @Override
    protected int moreData(int i) {
        return switch (i) {
            case 0 -> (int) Math.min(Short.MAX_VALUE, moved);
            case 1 -> filter.deny() ? 1 : 0;
            case 2 -> BATCH * 20 / PERIOD;
            default -> 0;
        };
    }

    public FilterList filter() {
        return filter;
    }

    public long moved() {
        return moved;
    }

    public Direction facing() {
        return getBlockState().getValue(TransferNodeBlock.FACING);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if ((level.getGameTime() + pos.asLong()) % PERIOD != 0) return;
        Direction out = state.getValue(TransferNodeBlock.FACING);
        Storage<ItemVariant> from = ItemPorts.neighbour(level, pos, out.getOpposite());
        Storage<ItemVariant> to = ItemPorts.neighbour(level, pos, out);
        boolean active = false;
        if (!on) setStatus("off");
        else if (from == null || !from.supportsExtraction()) setStatus("no_source");
        else if (to == null || !to.supportsInsertion()) setStatus("no_target");
        else if (!grid.canDraw(BATCH_ENERGY)) setStatus("no_power");
        else {
            long n = ItemPorts.move(from, to, v -> filter.test(v.toStack()), BATCH);
            if (n > 0) {
                grid.draw(BATCH_ENERGY);
                moved += n;
                active = true;
                setStatus("working");
                setChanged();
            } else {
                setStatus("waiting");
            }
        }
        if (state.getValue(TransferNodeBlock.LIT) != active) level.setBlock(pos, state.setValue(TransferNodeBlock.LIT, active), 3);
    }

    @Override
    public void button(ServerPlayer player, int id) {
        super.button(player, id);
        if (id == 1) filter.setDeny(!filter.deny());
        if (id == 2) for (int i = 0; i < filter.getContainerSize(); i++) filter.setGhost(i, ItemStack.EMPTY);
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }
    @Override public int[] getSlotsForFace(Direction side) { return new int[0]; }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AutoMenu(AutomationContent.TRANSFER_NODE_MENU, id, inventory, AutomationContent.NODE_SPEC, this, filter, data(), this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        filter.save(tag, "Filter", registries);
        tag.putLong("Moved", moved);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Filter")) filter.load(tag, "Filter", registries);
        moved = tag.getLong("Moved");
    }
}
