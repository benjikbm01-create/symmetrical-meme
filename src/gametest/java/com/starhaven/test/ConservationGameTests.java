package com.starhaven.test;

import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;
import java.util.function.ToLongFunction;

/**
 * Stage 6J resource-conservation audit: what the other suites did not cover. Storage blocks (battery, battery bank,
 * fuel storage tank, oxygen storage tanks) that are broken and placed again hold exactly what they held: nothing is lost
 * and nothing is created, and breaking drops exactly one item. (Before 6J a broken Battery Bank lost its charge: its loot
 * table did not copy the energy, unlike the Battery's.)
 */
public class ConservationGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    private record Store(Block block, java.util.function.Consumer<BlockEntity> fill, ToLongFunction<BlockEntity> amount) {}

    @GameTest(template = EMPTY_STRUCTURE)
    public void storageKeepsExactlyWhatItHeldWhenBroken(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        List<Store> stores = List.of(
            new Store(ModBlocks.BATTERY, be -> ((BatteryBlockEntity) be).setStored(12_345), be -> ((BatteryBlockEntity) be).stored()),
            new Store(ModBlocks.BATTERY_BANK, be -> ((BatteryBlockEntity) be).setStored(123_457), be -> ((BatteryBlockEntity) be).stored()),
            new Store(ModBlocks.FUEL_STORAGE_TANK, be -> ((FuelTankBlockEntity) be).add(1_234), be -> ((FuelTankBlockEntity) be).fuel()),
            new Store(ModBlocks.OXYGEN_STORAGE_TANK, be -> ((OxygenStorageBlockEntity) be).o2Put(777), be -> ((OxygenStorageBlockEntity) be).o2Stored()),
            new Store(ModBlocks.LARGE_OXYGEN_STORAGE_TANK, be -> ((OxygenStorageBlockEntity) be).o2Put(2_345),
                be -> ((OxygenStorageBlockEntity) be).o2Stored()));
        int x = 0;
        for (Store s : stores) {
            String name = BuiltInRegistries.BLOCK.getKey(s.block()).getPath();
            BlockPos pos = h.absolutePos(new BlockPos(1 + x, 2, 1));
            BlockPos again = h.absolutePos(new BlockPos(1 + x, 2, 3));
            x += 2;
            level.setBlockAndUpdate(pos, s.block().defaultBlockState());
            BlockEntity be = level.getBlockEntity(pos);
            check(be != null, name + " has its block entity");
            s.fill().accept(be);
            long held = s.amount().applyAsLong(be);
            check(held > 0, name + " filled: " + held);
            // break it with a pickaxe: exactly one item, carrying exactly what the block held
            List<ItemStack> drops = Block.getDrops(level.getBlockState(pos), level, pos, be, null, new ItemStack(Items.DIAMOND_PICKAXE));
            check(drops.size() == 1 && drops.get(0).getCount() == 1 && drops.get(0).is(s.block().asItem()),
                name + " drops exactly itself: " + drops);
            level.removeBlock(pos, false);
            // place the item again: the new block holds the same amount, not more, not less
            level.setBlockAndUpdate(again, s.block().defaultBlockState());
            BlockEntity placed = level.getBlockEntity(again);
            placed.applyComponentsFromItemStack(drops.get(0));
            long after = s.amount().applyAsLong(placed);
            check(after == held, name + " placed again holds " + after + ", it held " + held);
            // and an empty block drops an item that places empty (no phantom contents)
            level.setBlockAndUpdate(pos, s.block().defaultBlockState());
            List<ItemStack> empty = Block.getDrops(level.getBlockState(pos), level, pos, level.getBlockEntity(pos), null,
                new ItemStack(Items.DIAMOND_PICKAXE));
            level.removeBlock(pos, false);
            level.setBlockAndUpdate(pos, s.block().defaultBlockState());
            level.getBlockEntity(pos).applyComponentsFromItemStack(empty.get(0));
            check(s.amount().applyAsLong(level.getBlockEntity(pos)) == 0, name + " empty stays empty");
        }
        h.succeed();
    }
}
