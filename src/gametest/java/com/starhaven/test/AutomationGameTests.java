package com.starhaven.test;

import com.starhaven.automation.AutoFabricatorBlockEntity;
import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.AutomationBlocks;
import com.starhaven.automation.AutomationContent;
import com.starhaven.automation.CropHarvesterBlockEntity;
import com.starhaven.automation.ExcavationRules;
import com.starhaven.automation.ExcavatorBlockEntity;
import com.starhaven.automation.InductionFurnaceBlockEntity;
import com.starhaven.automation.ItemPorts;
import com.starhaven.automation.PlacedBlocks;
import com.starhaven.automation.SortingHubBlockEntity;
import com.starhaven.automation.StorageVaultBlockEntity;
import com.starhaven.automation.TransferNodeBlock;
import com.starhaven.automation.TransferNodeBlockEntity;
import com.starhaven.block.MachineBlock;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.FurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 7G: industry and automation — what each machine does, and the exploit checks of the brief (§67): duplication
 * (breaking mid-operation, hopper races, two players on one inventory), free power (every E a machine uses comes out
 * of a battery), loops (nodes feeding each other), invalid extraction (the Excavator against placed blocks, containers,
 * fluids, bedrock and protected areas), sided inventories, reload without catch-up, and finite ground.
 * The real chunk unload/reload is checked on a dedicated server ({@code runAutomationCheck}, docs/TESTING.md).
 */
public class AutomationGameTests implements FabricGameTest {

    private static final String FIELD = "starhaven:automation_field";

    /** Positions a test declares protected (stands in for Stage 7E's arenas through the same hook). */
    static final Set<BlockPos> PROTECTED = ConcurrentHashMap.newKeySet();

    static {
        ExcavationRules.protect((level, pos) -> PROTECTED.contains(pos));
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** A Battery Bank holding {@code energy} at {@code at} (it joins the grid of the machine it touches). */
    private static BatteryBlockEntity battery(GameTestHelper h, BlockPos at, long energy) {
        h.setBlock(at, ModBlocks.BATTERY_BANK);
        BatteryBlockEntity b = (BatteryBlockEntity) h.getBlockEntity(at);
        b.setStored(energy);
        return b;
    }

    private static int count(Container c, Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    private static int dropped(GameTestHelper h, Item item) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(20))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    private static BlockState facing(net.minecraft.world.level.block.Block block, Direction d) {
        return block.defaultBlockState().setValue(MachineBlock.FACING, d);
    }

    // ================================================================== Crop Harvester

    @GameTest(template = FIELD, timeoutTicks = 400)
    public void harvesterPicksWhatIsRipeAndReplants(GameTestHelper h) {
        BlockPos m = new BlockPos(7, 1, 1);
        h.setBlock(m, facing(AutomationBlocks.CROP_HARVESTER, Direction.NORTH));    // field lies south: x 3..11, z 2..10
        battery(h, m.west(), 100_000);
        BlockState farmland = Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        BlockPos[] ripe = {new BlockPos(4, 1, 3), new BlockPos(6, 1, 5), new BlockPos(9, 1, 8)};
        for (BlockPos p : ripe) {
            h.setBlock(p.below(), farmland);
            h.setBlock(p, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        }
        BlockPos young = new BlockPos(5, 1, 3);
        h.setBlock(young.below(), farmland);
        h.setBlock(young, ((CropBlock) Blocks.WHEAT).getStateForAge(3));
        BlockPos carrot = new BlockPos(10, 1, 4);
        h.setBlock(carrot.below(), farmland);
        h.setBlock(carrot, ((CropBlock) Blocks.CARROTS).getStateForAge(7));
        // sugar cane: a sand bank beside water, three tall
        BlockPos cane = new BlockPos(4, 1, 9);
        h.setBlock(cane.below(), Blocks.SAND);
        h.setBlock(cane.below().west(), Blocks.WATER);
        for (int y = 0; y < 3; y++) h.setBlock(cane.above(y), Blocks.SUGAR_CANE);
        // a melon grown by its stem, and one somebody put down (no stem): only the first is picked
        BlockPos stem = new BlockPos(7, 1, 9), melon = stem.east(), lone = new BlockPos(3, 1, 10);
        h.setBlock(stem.below(), farmland);
        h.setBlock(stem, Blocks.ATTACHED_MELON_STEM.defaultBlockState().setValue(AttachedStemBlock.FACING, Direction.EAST));
        h.setBlock(melon, Blocks.MELON);
        h.setBlock(lone, Blocks.MELON);
        BlockPos bush = new BlockPos(11, 1, 10);
        h.setBlock(bush.below(), Blocks.GRASS_BLOCK);
        h.setBlock(bush, Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3));
        CropHarvesterBlockEntity hv = (CropHarvesterBlockEntity) h.getBlockEntity(m);
        h.runAfterDelay(260, () -> {
            for (BlockPos p : ripe) {
                BlockState s = h.getBlockState(p);
                check(s.is(Blocks.WHEAT) && ((CropBlock) Blocks.WHEAT).getAge(s) <= 1, "ripe wheat replanted at " + p + ": " + s);
            }
            check(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(young)) == 3, "young wheat left alone");
            check(h.getBlockState(carrot).is(Blocks.CARROTS) && ((CropBlock) Blocks.CARROTS).getAge(h.getBlockState(carrot)) <= 1, "carrot replanted");
            check(h.getBlockState(cane).is(Blocks.SUGAR_CANE) && h.getBlockState(cane.above()).isAir(), "cane cut above its bottom block");
            check(h.getBlockState(melon).isAir(), "the stem's melon picked");
            check(h.getBlockState(lone).is(Blocks.MELON), "a placed melon (no stem) left alone");
            check(h.getBlockState(bush).getValue(SweetBerryBushBlock.AGE) == 1, "berry bush picked back to age 1");
            check(count(hv, Items.WHEAT) == 3, "3 wheat: " + count(hv, Items.WHEAT));
            check(count(hv, Items.CARROT) >= 1, "carrots kept (one went back in the ground): " + count(hv, Items.CARROT));
            check(count(hv, Items.SUGAR_CANE) == 2, "2 sugar cane: " + count(hv, Items.SUGAR_CANE));
            check(count(hv, Items.MELON_SLICE) >= 3, "melon slices: " + count(hv, Items.MELON_SLICE));
            int berries = count(hv, Items.SWEET_BERRIES);
            check(berries >= 2 && berries <= 3, "2-3 berries as by hand: " + berries);
            check(hv.harvested() == 7, "7 plants picked: " + hv.harvested());
            check(dropped(h, Items.WHEAT) == 0 && dropped(h, Items.SUGAR_CANE) == 0, "nothing spilled into the world");
            h.succeed();
        });
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public void harvesterWithoutPowerOrRoomPicksNothing(GameTestHelper h) {
        BlockPos m = new BlockPos(7, 1, 1);
        h.setBlock(m, facing(AutomationBlocks.CROP_HARVESTER, Direction.NORTH));
        BlockPos p = new BlockPos(7, 1, 3);
        h.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
        h.setBlock(p, ((CropBlock) Blocks.WHEAT).getStateForAge(7));
        CropHarvesterBlockEntity hv = (CropHarvesterBlockEntity) h.getBlockEntity(m);
        h.runAfterDelay(100, () -> {
            check(hv.status().equals("no_power"), "unpowered: " + hv.status());
            check(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(p)) == 7 && hv.harvested() == 0, "nothing picked without power");
            // powered but full of something else: the crop must stay (nothing dropped on the ground)
            for (int i = 0; i < CropHarvesterBlockEntity.SLOTS; i++) hv.setItem(i, new ItemStack(Items.DIRT, 64));
            battery(h, m.west(), 100_000);
        });
        h.runAfterDelay(190, () -> {
            check(hv.status().equals("full"), "full: " + hv.status());
            check(((CropBlock) Blocks.WHEAT).getAge(h.getBlockState(p)) == 7, "the ripe crop waits while the harvester is full");
            check(dropped(h, Items.WHEAT) == 0 && dropped(h, Items.WHEAT_SEEDS) == 0, "nothing dropped");
            h.succeed();
        });
    }

    // ================================================================== Excavator

    @GameTest(template = FIELD, timeoutTicks = 1800)
    public void excavatorDigsOnlyNaturalGroundAndUsesRealPower(GameTestHelper h) {
        BlockPos m = new BlockPos(7, 9, 1);
        h.setBlock(m, facing(AutomationBlocks.EXCAVATOR, Direction.NORTH));     // pit south: x 6..8, z 2..4 (size 3)
        BatteryBlockEntity bat = battery(h, m.west(), 100_000);
        BatteryBlockEntity bat2 = battery(h, m.east(), 100_000);
        for (int x = 6; x <= 8; x++) for (int y = 1; y <= 8; y++) for (int z = 2; z <= 4; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        BlockPos placed = new BlockPos(7, 5, 3);
        PlacedBlocks.mark(h.getLevel(), h.absolutePos(placed));                    // as if a player had placed it
        BlockPos chest = new BlockPos(6, 3, 2);
        h.setBlock(chest, Blocks.CHEST);
        ((ChestBlockEntity) h.getBlockEntity(chest)).setItem(0, new ItemStack(Items.DIAMOND, 3));
        BlockPos water = new BlockPos(8, 2, 4);
        h.setBlock(water, Blocks.WATER);
        h.setBlock(water.east(), Blocks.STONE);                                    // walls outside the pit keep it in
        h.setBlock(water.south(), Blocks.STONE);
        BlockPos bedrock = new BlockPos(7, 1, 3);
        h.setBlock(bedrock, Blocks.BEDROCK);
        BlockPos prot = new BlockPos(6, 7, 4);
        PROTECTED.add(h.absolutePos(prot));
        BlockPos brick = new BlockPos(8, 7, 2);
        h.setBlock(brick, Blocks.STONE_BRICKS);                                     // not natural ground
        ExcavatorBlockEntity ex = (ExcavatorBlockEntity) h.getBlockEntity(m);
        ex.setSizeIndex(0);
        ex.setFloor(h.absolutePos(new BlockPos(0, 1, 0)).getY());
        h.runAfterDelay(30, () -> {
            check(ex.status().equals("off") && ex.mined() == 0, "it waits for Start: " + ex.status());
            ex.setOn(true);
        });
        h.succeedWhen(() -> {
            if (!ex.status().equals("finished")) throw new GameTestAssertException("still digging: " + ex.status() + " layer " + ex.layer());
            check(h.getBlockState(placed).is(Blocks.STONE), "the placed block stays");
            for (Direction d : Direction.values()) {
                BlockPos n = placed.relative(d);
                check(h.getBlockState(n).is(Blocks.STONE), "and what touches it stays (" + d + ")");
            }
            check(h.getBlockState(chest).is(Blocks.CHEST) && ((ChestBlockEntity) h.getBlockEntity(chest)).getItem(0).getCount() == 3,
                "the chest and its contents stay");
            check(h.getBlockState(chest.east()).is(Blocks.STONE) && h.getBlockState(chest.above()).is(Blocks.STONE), "ground touching the chest stays");
            check(h.getBlockState(water).is(Blocks.WATER), "the water stays");
            check(h.getBlockState(water.west()).is(Blocks.STONE) && h.getBlockState(water.above()).is(Blocks.STONE)
                && h.getBlockState(water.north()).is(Blocks.STONE), "ground touching water is left as a wall");
            check(h.getBlockState(bedrock).is(Blocks.BEDROCK), "bedrock stays");
            check(h.getBlockState(prot).is(Blocks.STONE), "the protected block stays");
            check(h.getBlockState(brick).is(Blocks.STONE_BRICKS), "stone bricks are no natural ground");
            int air = 0;
            for (int x = 6; x <= 8; x++) for (int y = 1; y <= 8; y++) for (int z = 2; z <= 4; z++) if (h.getBlockState(new BlockPos(x, y, z)).isAir()) air++;
            check(air == ex.mined() && air > 20, "every block dug is counted: " + air + " vs " + ex.mined());
            check(count(ex, Items.COBBLESTONE) == ex.mined(), "one cobblestone per stone dug: " + count(ex, Items.COBBLESTONE));
            long used = 200_000 - bat.stored() - bat2.stored();
            check(used == ex.energyUsed() && used > 0, "every E used came out of the batteries: " + used + " vs " + ex.energyUsed());
            check(ex.energyUsed() >= (long) ex.mined() * 10 * ExcavatorBlockEntity.POWER, "stone costs 10 ticks x 40 E: " + ex.energyUsed());
            // finite: starting again digs nothing more
            int before = ex.mined();
            ex.restart();
            for (int i = 0; i < 400; i++) ex.serverTick(h.getLevel(), h.absolutePos(m), h.getBlockState(m));
            check(ex.mined() == before, "nothing more to dig after a restart: " + ex.mined());
            PROTECTED.remove(h.absolutePos(prot));
        });
    }

    // ================================================================== Transfer Node

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void nodeMovesOnlyWhatItsFilterAllows(GameTestHelper h) {
        BlockPos a = new BlockPos(1, 1, 1), n = new BlockPos(2, 1, 1), b = new BlockPos(3, 1, 1);
        h.setBlock(a, Blocks.CHEST);
        h.setBlock(n, AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.EAST));
        h.setBlock(b, Blocks.CHEST);
        BatteryBlockEntity bat = battery(h, n.above(), 100_000);
        ChestBlockEntity ca = (ChestBlockEntity) h.getBlockEntity(a), cb = (ChestBlockEntity) h.getBlockEntity(b);
        ca.setItem(0, new ItemStack(Items.IRON_INGOT, 40));
        ca.setItem(1, new ItemStack(Items.GOLD_INGOT, 10));
        TransferNodeBlockEntity node = (TransferNodeBlockEntity) h.getBlockEntity(n);
        node.filter().setGhost(0, new ItemStack(Items.IRON_INGOT, 64));
        h.runAfterDelay(200, () -> {
            check(count(cb, Items.IRON_INGOT) == 40 && count(ca, Items.IRON_INGOT) == 0, "all iron moved: " + count(cb, Items.IRON_INGOT));
            check(count(ca, Items.GOLD_INGOT) == 10 && count(cb, Items.GOLD_INGOT) == 0, "gold stays (not in the filter)");
            check(node.filter().getItem(0).getCount() == 1, "a filter slot holds an example, not items");
            long used = 100_000 - bat.stored();
            check(used == 10L * TransferNodeBlockEntity.BATCH_ENERGY, "8 E per batch of 4 (10 batches): " + used);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void nodesRespectEveryInventorysSides(GameTestHelper h) {
        // a vanilla furnace: from below only its result comes out (never the fuel or the input)
        BlockPos furnace = new BlockPos(1, 2, 1), node = new BlockPos(1, 1, 1), chest = new BlockPos(1, 0, 1);
        h.setBlock(furnace, Blocks.FURNACE);
        FurnaceBlockEntity f = (FurnaceBlockEntity) h.getBlockEntity(furnace);
        f.setItem(0, new ItemStack(Items.DIRT, 5));
        f.setItem(1, new ItemStack(Items.COAL, 4));
        f.setItem(2, new ItemStack(Items.IRON_INGOT, 6));
        h.setBlock(node, AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.DOWN));
        h.setBlock(chest, Blocks.CHEST);
        battery(h, node.east(), 100_000);
        // the Induction Furnace: a node on its side takes nothing (sides feed the input); one below takes the result
        BlockPos ind = new BlockPos(4, 2, 1);
        h.setBlock(ind, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
        InductionFurnaceBlockEntity fi = (InductionFurnaceBlockEntity) h.getBlockEntity(ind);
        fi.setOn(false);
        fi.setItem(InductionFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, 7));
        fi.setItem(InductionFurnaceBlockEntity.OUTPUT, new ItemStack(Items.IRON_INGOT, 2));
        h.setBlock(ind.east(), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.EAST));
        h.setBlock(ind.east(2), Blocks.CHEST);
        h.setBlock(ind.below(), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.DOWN));
        h.setBlock(ind.below(2), Blocks.CHEST);
        battery(h, ind.above(), 100_000);
        battery(h, ind.east().above(), 100_000);
        h.runAfterDelay(120, () -> {
            ChestBlockEntity c = (ChestBlockEntity) h.getBlockEntity(chest);
            check(count(c, Items.IRON_INGOT) == 6, "the furnace's result came out: " + count(c, Items.IRON_INGOT));
            check(f.getItem(0).getCount() == 5 && f.getItem(1).getCount() == 4, "input and fuel stayed in the furnace");
            ChestBlockEntity side = (ChestBlockEntity) h.getBlockEntity(ind.east(2)), below = (ChestBlockEntity) h.getBlockEntity(ind.below(2));
            check(side.isEmpty(), "nothing out of the Induction Furnace's side");
            check(count(below, Items.IRON_INGOT) == 2 && count(below, Items.RAW_IRON) == 0, "only the result out of its bottom");
            check(fi.getItem(InductionFurnaceBlockEntity.INPUT).getCount() == 7, "its input stayed");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void nodesFeedingEachOtherAndAHopperConserveEveryItem(GameTestHelper h) {
        // a ring of four chests and four nodes (items go round for ever) with a hopper feeding the first chest from a
        // fifth one above it: A -> N1 -> B -> N2 (down) -> C -> N3 -> D -> N4 (up) -> A, hopper E -> A
        BlockPos a = new BlockPos(1, 2, 1), b = new BlockPos(3, 2, 1), c = new BlockPos(3, 0, 1), d = new BlockPos(1, 0, 1);
        BlockPos e = new BlockPos(1, 4, 1), hopper = new BlockPos(1, 3, 1);
        for (BlockPos p : new BlockPos[]{a, b, c, d, e}) h.setBlock(p, Blocks.CHEST);
        h.setBlock(hopper, Blocks.HOPPER);
        h.setBlock(new BlockPos(2, 2, 1), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.EAST));
        h.setBlock(new BlockPos(3, 1, 1), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.DOWN));
        h.setBlock(new BlockPos(2, 0, 1), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.WEST));
        h.setBlock(new BlockPos(1, 1, 1), AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.UP));
        battery(h, new BlockPos(2, 2, 2), 1_000_000);
        battery(h, new BlockPos(3, 1, 2), 1_000_000);
        battery(h, new BlockPos(2, 0, 2), 1_000_000);
        battery(h, new BlockPos(1, 1, 2), 1_000_000);
        ((ChestBlockEntity) h.getBlockEntity(a)).setItem(0, new ItemStack(Items.REDSTONE, 64));
        ((ChestBlockEntity) h.getBlockEntity(a)).setItem(1, new ItemStack(Items.REDSTONE, 36));
        ((ChestBlockEntity) h.getBlockEntity(e)).setItem(0, new ItemStack(Items.REDSTONE, 50));
        BlockPos[] all = {a, b, c, d, e, hopper};
        int[] samples = {0};
        for (int t = 20; t <= 400; t += 20) {
            h.runAfterDelay(t, () -> {
                int sum = 0;
                for (BlockPos p : all) if (h.getBlockEntity(p) instanceof Container box) sum += count(box, Items.REDSTONE);
                check(sum == 150, "every redstone accounted for (" + sum + " of 150)");
                samples[0]++;
            });
        }
        h.runAfterDelay(450, () -> {
            check(samples[0] == 20, "checked 20 times");
            h.succeed();
        });
    }

    // ================================================================== Sorting Hub

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void hubSortsByFilterAndHoldsWhatHasNoRoom(GameTestHelper h) {
        BlockPos hub = new BlockPos(2, 2, 2);
        h.setBlock(hub, AutomationBlocks.SORTING_HUB);
        h.setBlock(hub.north(), Blocks.CHEST);
        h.setBlock(hub.east(), Blocks.CHEST);
        h.setBlock(hub.south(), Blocks.CHEST);
        h.setBlock(hub.below(), Blocks.HOPPER);      // a hopper under it: hubs never get emptied by automation
        battery(h, hub.above(), 100_000);
        SortingHubBlockEntity s = (SortingHubBlockEntity) h.getBlockEntity(hub);
        s.setMode(Direction.NORTH, SortingHubBlockEntity.FILTER);
        s.setFilter(Direction.NORTH, new ItemStack(Items.IRON_INGOT));
        s.setMode(Direction.EAST, SortingHubBlockEntity.FILTER);
        s.setFilter(Direction.EAST, new ItemStack(Items.GOLD_INGOT), new ItemStack(Items.GOLD_NUGGET));
        s.setMode(Direction.SOUTH, SortingHubBlockEntity.REST);
        ChestBlockEntity north = (ChestBlockEntity) h.getBlockEntity(hub.north());
        // the iron chest is full of stone: iron must wait in the hub, never spill into "the rest"
        for (int i = 0; i < 27; i++) north.setItem(i, new ItemStack(Items.STONE, 64));
        s.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
        s.setItem(1, new ItemStack(Items.GOLD_INGOT, 10));
        s.setItem(2, new ItemStack(Items.DIRT, 5));
        h.runAfterDelay(100, () -> {
            ChestBlockEntity east = (ChestBlockEntity) h.getBlockEntity(hub.east()), south = (ChestBlockEntity) h.getBlockEntity(hub.south());
            check(count(east, Items.GOLD_INGOT) == 10, "gold to its filter face");
            check(count(south, Items.DIRT) == 5, "dirt to the rest");
            check(count(south, Items.IRON_INGOT) == 0 && count(s, Items.IRON_INGOT) == 20, "iron waits for its own (full) face");
            check(s.status().equals("jammed"), "says it is stuck: " + s.status());
            check(((Container) h.getBlockEntity(hub.below())).isEmpty(), "the hopper pulled nothing out of the hub");
            north.setItem(0, ItemStack.EMPTY);                 // room for iron
        });
        h.runAfterDelay(200, () -> {
            check(count(north, Items.IRON_INGOT) == 20 && s.isEmpty(), "iron delivered once there was room");
            h.succeed();
        });
    }

    // ================================================================== Storage Vault

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void vaultSortsWithPowerOnlyAndKeepsEveryItem(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
        StorageVaultBlockEntity v = (StorageVaultBlockEntity) h.getBlockEntity(at);
        for (int i = 0; i < 10; i++) v.setItem(i * 7, new ItemStack(Items.COBBLESTONE, 5));
        v.setItem(3, new ItemStack(Items.IRON_INGOT, 20));
        v.setItem(50, new ItemStack(Items.IRON_INGOT, 50));
        v.setItem(100, new ItemStack(Items.DIAMOND, 1));
        ItemStack named = new ItemStack(Items.IRON_INGOT, 5);
        named.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Spare"));
        v.setItem(60, named);
        check(!v.sort(v.grid()), "no grid: no sort");
        check(v.getItem(0).getCount() == 5 && v.getItem(50).getCount() == 50, "unchanged without power");
        battery(h, at.east(), 100_000);
        h.runAfterDelay(5, () -> {
            check(v.sort(v.grid()), "sorted with power");
            check(count(v, Items.COBBLESTONE) == 50 && count(v, Items.IRON_INGOT) == 75 && count(v, Items.DIAMOND) == 1, "counts kept");
            int stacks = v.used();
            check(stacks == 5, "cobblestone 1 stack, iron 64+6, the named iron apart, diamond: " + stacks);
            check(v.getItem(0).is(Items.COBBLESTONE) && v.getItem(0).getCount() == 50, "ordered by id: " + v.getItem(0));
            boolean namedKept = false;
            for (int i = 0; i < v.getContainerSize(); i++) if (v.getItem(i).has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) namedKept = v.getItem(i).getCount() == 5;
            check(namedKept, "a renamed stack is not merged into plain ones");
            // the automation filter: only iron may come in from a hopper or node; a player may put anything in
            v.filter().setGhost(0, new ItemStack(Items.IRON_INGOT));
            ItemStack dirt = new ItemStack(Items.DIRT, 10);
            check(ItemPorts.insert(h.getLevel(), h.absolutePos(at.east()), Direction.WEST, dirt) == 0, "automation may not put dirt in");
            ItemStack iron = new ItemStack(Items.IRON_INGOT, 10);
            check(ItemPorts.insert(h.getLevel(), h.absolutePos(at.east()), Direction.WEST, iron) == 10, "iron is allowed");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void twoPlayersTakingTheSameStackGetItOnce(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
        StorageVaultBlockEntity v = (StorageVaultBlockEntity) h.getBlockEntity(at);
        v.setItem(0, new ItemStack(Items.DIAMOND, 64));
        ServerPlayer a = h.makeMockServerPlayerInLevel(), b = h.makeMockServerPlayerInLevel();
        a.moveTo(h.absoluteVec(at.getCenter().add(0, 1, 0)));
        b.moveTo(h.absoluteVec(at.getCenter().add(0, 1, 0)));
        AutoMenu ma = (AutoMenu) v.createMenu(1, a.getInventory(), a), mb = (AutoMenu) v.createMenu(2, b.getInventory(), b);
        ma.quickMoveStack(a, 0);
        mb.quickMoveStack(b, 0);
        int ia = a.getInventory().countItem(Items.DIAMOND), ib = b.getInventory().countItem(Items.DIAMOND);
        check(ia + ib + count(v, Items.DIAMOND) == 64, "64 diamonds in all: " + ia + " + " + ib + " + " + count(v, Items.DIAMOND));
        check(ia == 64 && ib == 0, "the first got them, the second nothing");
        // a ghost (filter) slot never hands out or eats an item
        int ghost = ma.filterStart();
        ma.setCarried(new ItemStack(Items.EMERALD, 12));
        ma.clicked(ghost, 0, net.minecraft.world.inventory.ClickType.PICKUP, a);
        check(ma.getCarried().getCount() == 12 && v.filter().getItem(0).getCount() == 1, "setting a filter takes nothing");
        ma.setCarried(ItemStack.EMPTY);
        ma.clicked(ghost, 0, net.minecraft.world.inventory.ClickType.PICKUP, a);
        check(ma.getCarried().isEmpty() && v.filter().getItem(0).isEmpty(), "clearing a filter gives nothing");
        ma.clicked(ghost, 0, net.minecraft.world.inventory.ClickType.QUICK_MOVE, a);
        check(a.getInventory().countItem(Items.EMERALD) == 0, "no emeralds appeared");
        h.succeed();
    }

    // ================================================================== Induction Furnace

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void inductionFurnaceSmeltsWithMeasuredPower(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
        InductionFurnaceBlockEntity f = (InductionFurnaceBlockEntity) h.getBlockEntity(at);
        f.setItem(InductionFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, 4));
        h.runAfterDelay(40, () -> {
            check(f.status().equals("no_power") && f.progress() == 0, "no power, no progress: " + f.status());
            battery(h, at.east(), 100_000);
        });
        h.runAfterDelay(470, () -> {
            check(count(f, Items.IRON_INGOT) == 4 && f.getItem(InductionFurnaceBlockEntity.INPUT).isEmpty(), "4 ingots");
            long used = 100_000 - ((BatteryBlockEntity) h.getBlockEntity(at.east())).stored();
            check(used == 4L * 100 * InductionFurnaceBlockEntity.POWER, "100 ticks x 30 E per ingot: " + used);
            check(Math.abs(f.experience() - 2.8f) < 0.01f, "experience kept: " + f.experience());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void breakingMachinesMidWorkDropsEverythingOnce(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
        battery(h, at.east(), 100_000);
        InductionFurnaceBlockEntity f = (InductionFurnaceBlockEntity) h.getBlockEntity(at);
        f.setItem(InductionFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_GOLD, 3));
        BlockPos fab = new BlockPos(4, 1, 1);
        h.setBlock(fab, facing(AutomationBlocks.AUTO_FABRICATOR, Direction.NORTH));
        battery(h, fab.west(), 100_000);
        AutoFabricatorBlockEntity af = (AutoFabricatorBlockEntity) h.getBlockEntity(fab);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        af.choose(p, FabricatorRecipes.byId("oxygen_tank").orElseThrow());
        af.setItem(0, new ItemStack(Items.IRON_INGOT, 3));
        af.setItem(1, new ItemStack(Items.COPPER_INGOT, 2));
        h.runAfterDelay(60, () -> {
            check(f.progress() > 30 && f.progress() < 100, "mid-smelt: " + f.progress());
            check(af.progress() > 30 && af.progress() < AutoFabricatorBlockEntity.CRAFT_TICKS, "mid-run: " + af.progress());
            h.destroyBlock(at);
            h.destroyBlock(fab);
        });
        h.runAfterDelay(70, () -> {
            check(dropped(h, Items.RAW_GOLD) == 3 && dropped(h, Items.GOLD_INGOT) == 0, "3 raw gold back, no ingot from half a smelt");
            check(dropped(h, Items.IRON_INGOT) == 3 && dropped(h, Items.COPPER_INGOT) == 2, "the fabricator's ingredients back once");
            check(dropped(h, ModItems.OXYGEN_TANK) == 0, "no tank from half a run");
            check(dropped(h, AutomationBlocks.INDUCTION_FURNACE.asItem()) <= 1 && dropped(h, AutomationBlocks.AUTO_FABRICATOR.asItem()) <= 1,
                "each machine at most once");
            h.succeed();
        });
    }

    // ================================================================== Auto-Fabricator

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void autoFabricatorMakesOnlyUnlockedBlueprintsAllOrNothing(GameTestHelper h) {
        BlockPos at = new BlockPos(2, 1, 2);
        h.setBlock(at, facing(AutomationBlocks.AUTO_FABRICATOR, Direction.NORTH));
        battery(h, at.west(), 1_000_000);
        h.setBlock(at.south(), Blocks.CHEST);                         // ingredients behind it
        ChestBlockEntity chest = (ChestBlockEntity) h.getBlockEntity(at.south());
        AutoFabricatorBlockEntity af = (AutoFabricatorBlockEntity) h.getBlockEntity(at);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        // a locked blueprint is refused (the Excavator needs Lunar Geology)
        check(!af.choose(p, FabricatorRecipes.byId("excavator").orElseThrow()) && af.recipe() == null, "locked blueprint refused");
        p.setAttached(ModAttachments.PLAYER, p.getAttachedOrCreate(ModAttachments.PLAYER).withDiscovery(AutomationContent.EXCAVATOR_RESEARCH));
        check(af.choose(p, FabricatorRecipes.byId("excavator").orElseThrow()), "unlocked for this player now");
        check(af.choose(p, FabricatorRecipes.byId("oxygen_tank").orElseThrow()), "oxygen tank (no research)");
        // enough for two tanks, short of a third
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 7));
        chest.setItem(1, new ItemStack(Items.COPPER_INGOT, 4));
        // hoppers may only put its blueprint's ingredients in
        check(!af.canPlaceItemThroughFace(0, new ItemStack(Items.DIRT), Direction.UP), "no dirt into its buffer");
        check(af.canPlaceItemThroughFace(0, new ItemStack(Items.IRON_INGOT), Direction.UP), "iron is an ingredient");
        h.runAfterDelay(2 * AutoFabricatorBlockEntity.CRAFT_TICKS + 60, () -> {
            check(af.made() == 2, "two tanks: " + af.made());
            check(count(af, ModItems.OXYGEN_TANK) == 2, "in its output");
            for (int i = AutoFabricatorBlockEntity.INPUTS; i < af.getContainerSize(); i++) {
                ItemStack s = af.getItem(i);
                if (s.is(ModItems.OXYGEN_TANK)) check(Oxygen.stored(s) == 0, "tanks come out empty");
            }
            check(count(chest, Items.IRON_INGOT) == 1 && count(chest, Items.COPPER_INGOT) == 0, "exactly two runs' worth taken");
            check(af.status().equals("missing"), "missing for a third: " + af.status());
            // the output can only be taken from below
            check(java.util.Arrays.stream(af.getSlotsForFace(Direction.UP)).noneMatch(s -> s >= AutoFabricatorBlockEntity.INPUTS)
                && java.util.Arrays.stream(af.getSlotsForFace(Direction.DOWN)).allMatch(s -> s >= AutoFabricatorBlockEntity.INPUTS),
                "results out of the bottom only, ingredients in from the top and sides");
            h.succeed();
        });
    }

    // ================================================================== reload: state kept, nothing caught up

    @GameTest(template = FIELD, timeoutTicks = 400)
    public void machinesKeepTheirStateAndNeverCatchUp(GameTestHelper h) {
        BlockPos fur = new BlockPos(1, 1, 1), ex = new BlockPos(7, 9, 1);
        h.setBlock(fur, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
        battery(h, fur.east(), 1_000_000);
        h.setBlock(ex, facing(AutomationBlocks.EXCAVATOR, Direction.NORTH));
        battery(h, ex.east(), 1_000_000);
        for (int x = 6; x <= 8; x++) for (int y = 1; y <= 8; y++) for (int z = 2; z <= 4; z++) h.setBlock(new BlockPos(x, y, z), Blocks.STONE);
        InductionFurnaceBlockEntity f = (InductionFurnaceBlockEntity) h.getBlockEntity(fur);
        f.setItem(InductionFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_COPPER, 8));
        ExcavatorBlockEntity e = (ExcavatorBlockEntity) h.getBlockEntity(ex);
        e.setSizeIndex(0);
        e.setFloor(h.absolutePos(new BlockPos(0, 1, 0)).getY());
        e.setOn(true);
        CompoundTag[] saved = new CompoundTag[2];
        int[] before = new int[4];
        var reg = h.getLevel().registryAccess();
        h.runAfterDelay(150, () -> {
            // "unload": save exactly what a chunk save writes, take the machines out of the world
            saved[0] = f.saveWithFullMetadata(reg);
            saved[1] = e.saveWithFullMetadata(reg);
            before[0] = f.progress();
            before[1] = count(f, Items.COPPER_INGOT);
            before[2] = e.mined();
            before[3] = e.layer();
            f.clearContent();
            e.clearContent();
            h.setBlock(fur, Blocks.AIR);
            h.setBlock(ex, Blocks.AIR);
        });
        // 120 ticks gone by with the machines away...
        h.runAfterDelay(270, () -> {
            h.setBlock(fur, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
            h.setBlock(ex, facing(AutomationBlocks.EXCAVATOR, Direction.NORTH));
            BlockEntity nf = h.getBlockEntity(fur), ne = h.getBlockEntity(ex);
            nf.loadWithComponents(saved[0], reg);
            ne.loadWithComponents(saved[1], reg);
            InductionFurnaceBlockEntity f2 = (InductionFurnaceBlockEntity) nf;
            ExcavatorBlockEntity e2 = (ExcavatorBlockEntity) ne;
            check(f2.progress() == before[0] && count(f2, Items.COPPER_INGOT) == before[1], "furnace back exactly as saved");
            check(e2.mined() == before[2] && e2.layer() == before[3] && e2.on(), "excavator back exactly as saved");
        });
        h.runAfterDelay(280, () -> {
            InductionFurnaceBlockEntity f2 = (InductionFurnaceBlockEntity) h.getBlockEntity(fur);
            ExcavatorBlockEntity e2 = (ExcavatorBlockEntity) h.getBlockEntity(ex);
            int fp = (f2.progress() - before[0] + 100) % 100;
            check(count(f2, Items.COPPER_INGOT) <= before[1] + 1 && fp <= 11, "the furnace went on from where it was (no 120-tick catch-up): " + fp);
            check(e2.mined() <= before[2] + 2, "the excavator dug at most what 10 ticks allow: " + (e2.mined() - before[2]));
            h.succeed();
        });
    }

    // ================================================================== content: blueprints, power, ids

    /** Status words and sentences are looked up by name (the screens build the keys): every one must exist. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyStatusHasAWordAndASentence(GameTestHelper h) throws Exception {
        com.google.gson.JsonObject lang;
        try (var in = AutomationGameTests.class.getResourceAsStream("/assets/starhaven/lang/en_us.json")) {
            lang = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
        }
        java.util.Map<String, String[]> all = java.util.Map.of(
            "crop_harvester", CropHarvesterBlockEntity.STATUSES, "excavator", ExcavatorBlockEntity.STATUSES,
            "transfer_node", TransferNodeBlockEntity.STATUSES, "sorting_hub", SortingHubBlockEntity.STATUSES,
            "storage_vault", StorageVaultBlockEntity.STATUSES, "induction_furnace", InductionFurnaceBlockEntity.STATUSES,
            "auto_fabricator", AutoFabricatorBlockEntity.STATUSES);
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (var e : all.entrySet()) {
            for (String s : e.getValue()) {
                for (String k : new String[]{"status.starhaven." + e.getKey() + "." + s, "screen.starhaven.auto.chip." + s}) {
                    if (!lang.has(k)) missing.add(k);
                }
            }
            for (String k : new String[]{"block.starhaven." + e.getKey(), "tooltip.starhaven." + e.getKey(), "fabricator.starhaven.desc." + e.getKey()}) {
                if (!lang.has(k)) missing.add(k);
            }
        }
        for (Direction d : Direction.values()) if (!lang.has("screen.starhaven.auto.face." + d.getSerializedName())) missing.add("face " + d);
        for (String m : new String[]{"off", "filter", "rest"}) {
            if (!lang.has("screen.starhaven.auto.hub.mode." + m) || !lang.has("screen.starhaven.auto.hub.mode_tip." + m)) missing.add("mode " + m);
        }
        check(missing.isEmpty(), "missing text: " + missing);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyMachineHasACostAPowerDrawAndAScreen(GameTestHelper h) {
        String[] ids = {"crop_harvester", "excavator", "transfer_node", "sorting_hub", "storage_vault", "induction_furnace", "auto_fabricator"};
        for (String id : ids) {
            var r = FabricatorRecipes.byId(id).orElseThrow(() -> new GameTestAssertException("no blueprint " + id));
            int raw = r.parts().stream().mapToInt(p -> p.count()).sum();
            check(raw >= 5, id + ": a meaningful cost (" + raw + " items)");
            check(r.parts().stream().anyMatch(p -> p.item() == ModItems.TITANIUM_INGOT), id + ": needs titanium (after the Moon)");
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(com.starhaven.Starhaven.id(id));
            check(block.defaultBlockState().is(com.starhaven.registry.ModTags.POWER_CONDUCTORS), id + " joins power grids");
            check(block.asItem() != Items.AIR, id + " has an item");
        }
        check(new CropHarvesterBlockEntity(BlockPos.ZERO, AutomationBlocks.CROP_HARVESTER.defaultBlockState()).power() > 0, "harvester draws power");
        check(ExcavatorBlockEntity.POWER > 0 && InductionFurnaceBlockEntity.POWER > 0 && AutoFabricatorBlockEntity.POWER > 0
            && TransferNodeBlockEntity.BATCH_ENERGY > 0 && SortingHubBlockEntity.BATCH_ENERGY > 0 && StorageVaultBlockEntity.SORT_ENERGY > 0,
            "every machine draws power");
        h.succeed();
    }
}
