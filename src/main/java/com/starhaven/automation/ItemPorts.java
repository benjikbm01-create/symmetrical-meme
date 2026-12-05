package com.starhaven.automation;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

/**
 * Moving items between a machine and the inventories it touches (Stage 7G), through the Fabric Transfer API: chests,
 * barrels, hoppers, furnaces, every Starhaven machine and other mods' storage, each as its own side allows (a
 * furnace's bottom gives only its result, its side takes only fuel — whatever the block says). Every move is one
 * transaction: what leaves one inventory arrives in the other or stays where it was (nothing duplicated, nothing lost).
 * Only the six neighbouring blocks; nothing remote, nothing in another dimension, nothing in an unloaded chunk.
 */
public final class ItemPorts {

    private ItemPorts() {}

    /** The inventory of the block on side {@code dir} of {@code pos}, seen through its face toward {@code pos}. */
    @Nullable
    public static Storage<ItemVariant> neighbour(ServerLevel level, BlockPos pos, Direction dir) {
        BlockPos at = pos.relative(dir);
        if (!level.isLoaded(at)) return null;
        return ItemStorage.SIDED.find(level, at, dir.getOpposite());
    }

    /** Moves up to {@code max} items that pass {@code filter} from one inventory to another; returns how many moved. */
    public static long move(@Nullable Storage<ItemVariant> from, @Nullable Storage<ItemVariant> to, Predicate<ItemVariant> filter, long max) {
        if (from == null || to == null || from == to || max <= 0) return 0;
        return StorageUtil.move(from, to, filter, max, null);
    }

    /**
     * Inserts as much of {@code stack} as fits into the neighbour on side {@code dir}; shrinks the stack by what went
     * in and returns that number.
     */
    public static int insert(ServerLevel level, BlockPos pos, Direction dir, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        Storage<ItemVariant> to = neighbour(level, pos, dir);
        if (to == null || !to.supportsInsertion()) return 0;
        try (Transaction tx = Transaction.openOuter()) {
            long in = to.insert(ItemVariant.of(stack), stack.getCount(), tx);
            if (in > 0) {
                tx.commit();
                stack.shrink((int) in);
            }
            return (int) in;
        }
    }

    /**
     * Pushes a machine's output slots into the inventories on the given sides: up to {@code max} items in all. Returns
     * how many moved.
     */
    public static int push(ServerLevel level, BlockPos pos, List<ItemStack> outputs, List<Direction> sides, int max) {
        int moved = 0;
        for (Direction d : sides) {
            for (ItemStack s : outputs) {
                if (moved >= max) return moved;
                if (s.isEmpty()) continue;
                ItemStack part = s.copyWithCount(Math.min(s.getCount(), max - moved));
                int n = insert(level, pos, d, part);
                s.shrink(n);
                moved += n;
            }
        }
        return moved;
    }
}
