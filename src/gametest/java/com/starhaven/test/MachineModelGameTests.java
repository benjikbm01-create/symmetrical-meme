package com.starhaven.test;

import com.starhaven.block.BatteryBlock;
import com.starhaven.block.FabricatorBlock;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.MachineForm;
import com.starhaven.block.MachineForms;
import com.starhaven.block.MachinePartBlock;
import com.starhaven.block.MachineShapeData;
import com.starhaven.block.MultiblockMachineBlock;
import com.starhaven.block.OxygenGeneratorBlock;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.infra.FusionReactor;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraItems;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FormKeeper;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Stage 7 (7B pilot): the shaped machine models' server side — shapes per facing, multi-block placement with
 * obstruction checks, one drop whatever part is broken (no duplication), the migration of single-block machines from
 * older saves (assembled when there is free air, else kept compact; never deleted, contents kept), and the state the
 * models show following the machines' real contents (stored energy, water, oxygen, output, crafting).
 */
public final class MachineModelGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    // ================================================================== shapes

    @GameTest(template = EMPTY_STRUCTURE)
    public void shapedMachinesHaveShapesPerFacing(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos at = h.absolutePos(new BlockPos(1, 2, 1));
        for (Block b : List.of(ModBlocks.BATTERY_BANK, ModBlocks.OXYGEN_GENERATOR, ModBlocks.FABRICATOR, ModBlocks.WIND_TURBINE,
                InfraBlocks.FUSION_REACTOR, ModBlocks.BATTERY, ModBlocks.FUEL_CELL_GENERATOR,     // + batch b02
                ModBlocks.OXYGEN_DISTRIBUTOR, ModBlocks.OXYGEN_REFILL_STATION)) {                 // + batch b03
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockState s = b.defaultBlockState().setValue(MachineBlock.FACING, d);
                VoxelShape shape = s.getShape(l, at, CollisionContext.empty());
                check(!shape.isEmpty(), b + " " + d + " has a shape");
                var box = shape.bounds();
                check(box.minX >= 0 && box.minY >= 0 && box.minZ >= 0 && box.maxX <= 1 && box.maxY <= 1 && box.maxZ <= 1, b + " shape inside its block");
                check(!s.canOcclude(), b + " does not hide its neighbours' faces (shaped model)");
                if (s.hasProperty(MultiblockMachineBlock.ASSEMBLED)) {
                    check(!s.setValue(MultiblockMachineBlock.ASSEMBLED, true).getShape(l, at, CollisionContext.empty()).isEmpty(), b + " assembled shape");
                }
            }
        }
        // a lopsided shape turns with the block: the Oxygen Generator's top valve sits back-right of north
        var north = ModBlocks.OXYGEN_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH).getShape(l, at, CollisionContext.empty());
        var south = ModBlocks.OXYGEN_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH).getShape(l, at, CollisionContext.empty());
        check(!north.toAabbs().equals(south.toAabbs()), "north and south shapes differ");
        // batch b02: shaped from their delivered collision groups; the Fuel Cell's fuel inlet sits back-right of north
        for (Block b : List.of(ModBlocks.BATTERY, ModBlocks.FUEL_CELL_GENERATOR)) {
            String key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
            check(MachineShapeData.BOXES.containsKey(key), "shape data for " + key);
            check(net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(net.minecraft.world.phys.shapes.Shapes.block(), b.defaultBlockState().getShape(l, at, CollisionContext.empty()), net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST), key + " is not a full cube");
        }
        // batch b03: the oxygen tanks have no facing (symmetric models), the distributor and refill station do
        for (Block b : List.of(ModBlocks.OXYGEN_STORAGE_TANK, ModBlocks.LARGE_OXYGEN_STORAGE_TANK, ModBlocks.OXYGEN_DISTRIBUTOR,
                ModBlocks.OXYGEN_REFILL_STATION)) {
            String key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
            check(MachineShapeData.BOXES.containsKey(key), "shape data for " + key);
            VoxelShape shape = b.defaultBlockState().getShape(l, at, CollisionContext.empty());
            check(!shape.isEmpty() && net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(net.minecraft.world.phys.shapes.Shapes.block(),
                shape, net.minecraft.world.phys.shapes.BooleanOp.ONLY_FIRST), key + " is shaped, not a full cube");
            check(!b.defaultBlockState().canOcclude(), key + " does not hide its neighbours' faces (shaped model)");
        }
        var dNorth = ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH).getShape(l, at, CollisionContext.empty());
        var dEast = ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST).getShape(l, at, CollisionContext.empty());
        check(!dNorth.toAabbs().equals(dEast.toAabbs()), "distributor north and east shapes differ (the wall plate is at the back)");
        var fcNorth = ModBlocks.FUEL_CELL_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH).getShape(l, at, CollisionContext.empty());
        var fcEast = ModBlocks.FUEL_CELL_GENERATOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.EAST).getShape(l, at, CollisionContext.empty());
        check(!fcNorth.toAabbs().equals(fcEast.toAabbs()), "fuel cell north and east shapes differ");
        // every part cell has a shape
        for (MachineForm f : List.of(MachineForms.FUSION, MachineForms.WIND)) {
            for (int i = 0; i < f.cells.size(); i++) check(MachineShapeData.BOXES.containsKey(f.name + "/" + i), "shape for " + f.name + " cell " + i);
            check(MachineShapeData.BOXES.containsKey(f.name + "/compact"), "shape for compact " + f.name);
        }
        h.succeed();
    }

    // ================================================================== placement

    private static FakePlayer builder(GameTestHelper h, Direction looking) {
        FakePlayer p = FakePlayer.get(h.getLevel());
        p.setGameMode(GameType.SURVIVAL);
        p.setYRot(looking.toYRot());
        p.setYHeadRot(looking.toYRot());
        p.getInventory().clearContent();
        return p;
    }

    /** Right-clicks the top of {@code ground} with one {@code item}, as a player would. */
    private static boolean place(GameTestHelper h, FakePlayer p, Item item, BlockPos groundRel) {
        BlockPos ground = h.absolutePos(groundRel);
        if (h.getBlockState(groundRel).canBeReplaced()) h.setBlock(groundRel, Blocks.SMOOTH_STONE);
        ItemStack stack = new ItemStack(item);
        p.setItemInHand(InteractionHand.MAIN_HAND, stack);
        p.moveTo(Vec3.atCenterOf(ground).add(0, 1, -3));
        var r = stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
        return r.consumesAction() && stack.isEmpty();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void fusionReactorNeedsItsFullFootprint(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        FakePlayer p = builder(h, Direction.SOUTH);      // looking south: the reactor faces north, extends east and south
        BlockPos origin = new BlockPos(1, 2, 1);
        h.setBlock(origin.east().above(), Blocks.STONE);   // in the way (upper front-right cell)
        check(!place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "blocked: not placed");
        check(h.getBlockState(origin).isAir(), "nothing placed when blocked");
        h.setBlock(origin.east().above(), Blocks.AIR);
        check(place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "free: placed (one item used)");
        BlockState c = h.getBlockState(origin);
        check(c.is(InfraBlocks.FUSION_REACTOR) && c.getValue(MultiblockMachineBlock.ASSEMBLED) && c.getValue(MachineBlock.FACING) == Direction.NORTH,
            "controller assembled, facing north: " + c);
        MachineForm f = MachineForms.FUSION;
        for (int i = 1; i < f.cells.size(); i++) {
            BlockPos cell = f.cell(h.absolutePos(origin), Direction.NORTH, i);
            check(f.isOwnPart(l.getBlockState(cell), Direction.NORTH, i), "part " + i + " at " + cell + ": " + l.getBlockState(cell));
        }
        check(h.getBlockState(origin.east().south().above()).is(InfraBlocks.FUSION_REACTOR_PART), "the back-right top cell is a part (extends right and back)");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void windTurbineNeedsItsColumnAndBladeSweep(GameTestHelper h) {
        FakePlayer p = builder(h, Direction.NORTH);       // the turbine faces south
        BlockPos origin = new BlockPos(3, 2, 3);
        h.setBlock(origin.above(3).east(), Blocks.STONE);   // in the blade sweep, not in the column
        check(!place(h, p, ModItems.WIND_TURBINE, origin.below()), "blade sweep blocked: not placed");
        h.setBlock(origin.above(3).east(), Blocks.AIR);
        check(place(h, p, ModItems.WIND_TURBINE, origin.below()), "placed");
        check(MultiblockMachineBlock.assembled(h.getBlockState(origin)), "assembled");
        check(h.getBlockState(origin.above()).is(ModBlocks.WIND_TURBINE_PART) && h.getBlockState(origin.above(2)).is(ModBlocks.WIND_TURBINE_PART),
            "mast and nacelle parts");
        check(h.getBlockState(origin.above(2)).getValue(MachinePartBlock.PART) == 2, "the nacelle is part 2");
        h.succeed();
    }

    // ================================================================== one drop, no duplication

    private static int count(GameTestHelper h, BlockPos centreRel, Item item) {
        int n = 0;
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(centreRel)).inflate(4))) {
            if (e.getItem().is(item)) n += e.getItem().getCount();
        }
        return n;
    }

    private static void clearItems(GameTestHelper h, BlockPos centreRel) {
        for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(centreRel)).inflate(6))) e.discard();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void breakingAnyPartDropsTheMachineOnce(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        FakePlayer p = builder(h, Direction.SOUTH);
        BlockPos origin = new BlockPos(1, 2, 1);
        clearItems(h, origin);
        check(place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "placed");
        ((FusionReactor) l.getBlockEntity(h.absolutePos(origin))).setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 3));
        // a survival player with a pickaxe breaks the top back-right part
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        BlockPos part = origin.east().south().above();
        check(p.gameMode.destroyBlock(h.absolutePos(part)), "the part breaks");
        MachineForm f = MachineForms.FUSION;
        for (int i = 0; i < f.cells.size(); i++) {
            check(l.getBlockState(f.cell(h.absolutePos(origin), Direction.NORTH, i)).isAir(), "cell " + i + " empty after breaking");
        }
        check(count(h, origin, InfraItems.FUSION_REACTOR) == 1, "exactly one reactor dropped: " + count(h, origin, InfraItems.FUSION_REACTOR));
        check(count(h, origin, InfraItems.FUSION_FUEL_PELLET) == 3, "its pellets dropped once: " + count(h, origin, InfraItems.FUSION_FUEL_PELLET));
        clearItems(h, origin);
        // breaking the controller itself: one drop, parts gone
        check(place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "placed again");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
        check(p.gameMode.destroyBlock(h.absolutePos(origin)), "the controller breaks");
        check(h.getBlockState(origin.above().east().south()).isAir(), "parts removed with it");
        check(count(h, origin, InfraItems.FUSION_REACTOR) == 1, "one reactor: " + count(h, origin, InfraItems.FUSION_REACTOR));
        clearItems(h, origin);
        // removed without breaking (a command, an explosion, another mod): the machine still drops once
        check(place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "placed a third time");
        l.removeBlock(h.absolutePos(origin.above()), false);
        check(h.getBlockState(origin).isAir() && h.getBlockState(origin.east()).isAir(), "whole machine gone");
        check(count(h, origin, InfraItems.FUSION_REACTOR) == 1, "one reactor: " + count(h, origin, InfraItems.FUSION_REACTOR));
        clearItems(h, origin);
        // without the right tool nothing drops (as for the single block), and nothing is duplicated in creative
        check(place(h, p, ModItems.WIND_TURBINE, new BlockPos(6, 1, 6)), "turbine placed");
        p.setGameMode(GameType.CREATIVE);
        check(p.gameMode.destroyBlock(h.absolutePos(new BlockPos(6, 4, 6))), "creative breaks the nacelle");
        check(h.getBlockState(new BlockPos(6, 2, 6)).isAir(), "turbine gone");
        check(count(h, new BlockPos(6, 2, 6), ModItems.WIND_TURBINE) == 0, "creative: no drop");
        p.setGameMode(GameType.SURVIVAL);
        h.succeed();
    }

    // ================================================================== old saves

    /** A Stage 6 reactor's saved data (what FusionReactor wrote before Stage 7: no form marker). */
    private static CompoundTag stage6Reactor(GameTestHelper h) {
        CompoundTag t = new CompoundTag();
        t.putInt("StarhavenDataVersion", 4);
        ListTag items = new ListTag();
        CompoundTag slot = (CompoundTag) new ItemStack(InfraItems.FUSION_FUEL_PELLET, 5).save(h.getLevel().registryAccess());
        slot.putByte("Slot", (byte) 0);
        items.add(slot);
        t.put("Items", items);
        t.putLong("Charge", 123_456);
        t.putBoolean("On", true);
        t.putLong("Produced", 777);
        t.putInt("PelletsUsed", 2);
        return t;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void oldSingleBlockMachinesMigrateSafely(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos open = new BlockPos(1, 2, 1), cramped = new BlockPos(5, 2, 1);
        BlockPos turbineOpen = new BlockPos(1, 2, 6), turbineUnder = new BlockPos(5, 2, 6);
        for (BlockPos r : List.of(open, cramped)) {
            h.setBlock(r, InfraBlocks.FUSION_REACTOR.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
            FusionReactor fr = (FusionReactor) l.getBlockEntity(h.absolutePos(r));
            fr.loadWithComponents(stage6Reactor(h), l.registryAccess());
            check(fr.form().pending(), "a loaded Stage 6 reactor is offered the migration");
        }
        h.setBlock(cramped.south(), Blocks.STONE);         // a wall behind it: no room for the 2 x 2 x 2 form
        for (BlockPos t : List.of(turbineOpen, turbineUnder)) {
            h.setBlock(t, ModBlocks.WIND_TURBINE.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
            ((EnvironmentGenerator) l.getBlockEntity(h.absolutePos(t))).loadWithComponents(new CompoundTag(), l.registryAccess());
        }
        h.setBlock(turbineUnder.above(2), Blocks.GLASS);    // a roof two blocks up: stays a compact turbine
        // a new one placed by code (not loaded) is never migrated
        BlockPos fresh = new BlockPos(1, 2, 9);
        h.setBlock(fresh, InfraBlocks.FUSION_REACTOR);
        check(!((FusionReactor) l.getBlockEntity(h.absolutePos(fresh))).form().pending(), "a new block entity needs no migration");
        h.runAfterDelay(10, () -> {
            BlockState a = h.getBlockState(open), b = h.getBlockState(cramped);
            check(a.is(InfraBlocks.FUSION_REACTOR) && a.getValue(MultiblockMachineBlock.ASSEMBLED), "free air: assembled " + a);
            check(MachineForms.FUSION.partsPresent(l, h.absolutePos(open), Direction.NORTH) == 7, "seven parts placed");
            check(b.is(InfraBlocks.FUSION_REACTOR) && !b.getValue(MultiblockMachineBlock.ASSEMBLED), "no room: kept compact " + b);
            check(h.getBlockState(cramped.east()).isAir(), "nothing placed around the compact one");
            for (BlockPos r : List.of(open, cramped)) {
                FusionReactor fr = (FusionReactor) l.getBlockEntity(h.absolutePos(r));
                check(fr.fuel().getCount() == 5 && fr.charge() == 123_456 && fr.produced() == 777 && fr.pelletsUsed() == 2,
                    "contents and counters kept at " + r + ": " + fr.fuel() + " " + fr.charge());
                check(!fr.form().pending(), "migration done once");
                CompoundTag saved = fr.saveWithoutMetadata(l.registryAccess());
                check(saved.getInt(FormKeeper.KEY) == 1, "the marker is saved: never migrated again");
            }
            check(MultiblockMachineBlock.assembled(h.getBlockState(turbineOpen)), "open turbine assembled");
            check(!MultiblockMachineBlock.assembled(h.getBlockState(turbineUnder)) && h.getBlockState(turbineUnder.above()).isAir(),
                "roofed turbine kept compact, nothing placed");
            check(!MultiblockMachineBlock.assembled(h.getBlockState(fresh)), "the code-placed reactor stays as placed");
            h.succeed();
        });
    }

    // ================================================================== state shown by the models

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void indicatorsFollowRealContents(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos bank = new BlockPos(1, 2, 1), gen = new BlockPos(4, 2, 1), fab = new BlockPos(7, 2, 1);
        h.setBlock(bank, ModBlocks.BATTERY_BANK);
        h.setBlock(gen, ModBlocks.OXYGEN_GENERATOR);
        h.setBlock(fab, ModBlocks.FABRICATOR);
        BatteryBlockEntity b = (BatteryBlockEntity) l.getBlockEntity(h.absolutePos(bank));
        OxygenGeneratorBlockEntity o = (OxygenGeneratorBlockEntity) l.getBlockEntity(h.absolutePos(gen));
        b.setStored(b.capacity());
        o.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.WATER_BUCKET));
        FabricatorBlock.startWork(l, h.absolutePos(fab));
        check(h.getBlockState(fab).getValue(FabricatorBlock.WORKING), "the gantry runs after a craft");
        h.runAfterDelay(25, () -> {
            check(h.getBlockState(bank).getValue(BatteryBlock.CHARGE) == 4, "full bank: four segments lit");
            check(o.water() > 0 && h.getBlockState(gen).getValue(OxygenGeneratorBlock.WATER) == OxygenGeneratorBlock.level(o.water(), 16)
                    && h.getBlockState(gen).getValue(OxygenGeneratorBlock.WATER) > 0, "the cell shows the water taken: " + o.water());
            b.setStored(b.capacity() / 2);
        });
        h.runAfterDelay(50, () -> check(h.getBlockState(bank).getValue(BatteryBlock.CHARGE) == 2, "half: two segments"));
        h.runAfterDelay(55, () -> b.setStored(0));
        h.runAfterDelay(80, () -> {
            check(h.getBlockState(bank).getValue(BatteryBlock.CHARGE) == 0, "empty: none lit");
            check(!h.getBlockState(fab).getValue(FabricatorBlock.WORKING), "the gantry parks again after " + FabricatorBlock.WORK_TICKS + " ticks");
            check(h.getBlockState(gen).getValue(OxygenGeneratorBlock.OXYGEN) == 0, "no power: no oxygen made, buffer bars dark");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void assembledReactorCoolsOnItsSidesAndPowersThroughParts(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        FakePlayer p = builder(h, Direction.SOUTH);
        BlockPos origin = new BlockPos(1, 2, 1);
        check(place(h, p, InfraItems.FUSION_REACTOR, origin.below()), "placed");
        // ice against two sides of the machine, both touching part cells only (not the controller)
        h.setBlock(origin.east(2).above(), Blocks.ICE);       // east side
        h.setBlock(origin.south(2).east(), Blocks.PACKED_ICE); // south side
        // a battery bank touching only a part (the back-right lower cell): power flows through the parts
        BlockPos bank = origin.east(2).south();                // east of the back-right lower cell
        h.setBlock(bank, ModBlocks.BATTERY_BANK);
        FusionReactor fr = (FusionReactor) l.getBlockEntity(h.absolutePos(origin));
        fr.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 1));
        BlockPos bankPos = bank;
        h.runAfterDelay(60, () -> {
            check(fr.coolant() == 2, "two sides of the 2 x 2 x 2 machine are cooled: " + fr.coolant());
            check(fr.status().equals("running") && fr.lastOutput() > 0, "running: " + fr.status() + " " + fr.lastOutput());
            BatteryBlockEntity bb = (BatteryBlockEntity) l.getBlockEntity(h.absolutePos(bankPos));
            check(bb.stored() > 0, "the bank touching a part is charged: " + bb.stored());
            check(h.getBlockState(origin).getValue(MachineBlock.LIT), "lit while running (core glows, panel on)");
            check(fr.load() > 0, "the core's pulse follows the output: load " + fr.load());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void turbineSpinsOnlyWithClearBlades(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        FakePlayer p = builder(h, Direction.NORTH);
        BlockPos origin = new BlockPos(3, 2, 3);
        check(place(h, p, ModItems.WIND_TURBINE, origin.below()), "placed");
        EnvironmentGenerator t = (EnvironmentGenerator) l.getBlockEntity(h.absolutePos(origin));
        h.runAfterDelay(45, () -> {
            boolean sky = l.canSeeSky(h.absolutePos(origin.above(3)));
            if (sky) {
                check(t.output() > 0 && t.spin() > 0, "wind in the open: output " + t.output() + ", rotor step " + t.spin());
            }
            h.setBlock(origin.above(2).west(), Blocks.STONE);   // into the blade sweep
        });
        h.runAfterDelay(90, () -> {
            check(t.output() == 0 && t.spin() == 0 && t.status().equals(l.canSeeSky(h.absolutePos(origin.above(3))) ? "wind_blocked" : t.status()),
                "blades blocked: stopped (" + t.status() + ", " + t.output() + ")");
            check(MultiblockMachineBlock.assembled(h.getBlockState(origin)), "still whole (a blocked sweep never breaks it)");
            h.succeed();
        });
    }
}
