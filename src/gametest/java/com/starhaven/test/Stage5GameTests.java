package com.starhaven.test;

import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.industry.IndustryMachine;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Stage 5, checkpoint 5A: environment-powered generators only work in their environment and say why; industry
 * machines turn real inputs and power into their outputs (nothing from nothing); habitat pressure states are honest;
 * the retired Recovery Beacon salvages into its parts.
 */
public final class Stage5GameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void ventGeneratorNeedsVentAndWater(GameTestHelper h) {
        BlockPos gen = new BlockPos(2, 2, 2);
        h.setBlock(gen, ModBlocks.VENT_GENERATOR);
        h.runAfterDelay(25, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("vent_dry"), "dry: " + g.status() + " " + g.output());
            h.setBlock(gen.above(), Blocks.WATER);
            h.setBlock(gen.north(), Blocks.WATER);
        });
        h.runAfterDelay(50, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("vent_none"), "water but no vent: " + g.status());
            h.setBlock(gen.below(), ModBlocks.HYDROTHERMAL_VENT);
        });
        h.runAfterDelay(75, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 35, "one vent: 35 E/t, got " + g.output() + " (" + g.status() + ")");
            h.setBlock(gen.below().east(), ModBlocks.HYDROTHERMAL_VENT);
            h.setBlock(gen.below().west(), ModBlocks.HYDROTHERMAL_VENT);
        });
        h.runAfterDelay(100, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 70, "capped at two vents: " + g.output());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 120)
    public void geothermalNeedsLavaBelow(GameTestHelper h) {
        BlockPos gen = new BlockPos(2, 4, 2);
        h.setBlock(gen, ModBlocks.GEOTHERMAL_GENERATOR);
        h.runAfterDelay(25, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("geo_none"), "no lava: " + g.status());
            h.setBlock(gen.below(2), Blocks.LAVA);
            h.setBlock(gen.below(2).east(), Blocks.LAVA);
        });
        h.runAfterDelay(50, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 50, "two lava blocks on Earth: 50 E/t, got " + g.output());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void windTurbineFollowsTheAir(GameTestHelper h) {
        check(EnvironmentGenerator.windDensity(h.getLevel()) == 1.0, "Earth air density 1");
        BlockPos gen = new BlockPos(2, 6, 2);
        h.setBlock(gen, ModBlocks.WIND_TURBINE);
        h.setBlock(gen.above(2), Blocks.STONE);   // GameTest areas are stacked: test the roofed case, which is certain
        h.runAfterDelay(50, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("wind_sheltered"), "roofed over: " + g.status());
            h.succeed();
        });
    }

    /** Arc furnace: an iridium ingot and 600 ticks of 160 E/t become three conductive alloy; no power, no work. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 900)
    public void arcFurnaceTurnsPowerAndIridiumIntoAlloy(GameTestHelper h) {
        BlockPos furnace = new BlockPos(2, 1, 2), battery = new BlockPos(1, 1, 2);
        h.setBlock(furnace, ModBlocks.ARC_FURNACE);
        h.runAfterDelay(5, () -> {
            var f = (IndustryMachine) h.getBlockEntity(furnace);
            f.setItem(0, new ItemStack(ModItems.IRIDIUM_INGOT, 1));
        });
        h.runAfterDelay(20, () -> {
            var f = (IndustryMachine) h.getBlockEntity(furnace);
            check(f.statusKey().equals("no_power"), "no power: " + f.statusKey());
            // one batch is 96,000 E: more than a Battery (40,000) holds, so a Battery Bank (120,000)
            h.setBlock(battery, ModBlocks.BATTERY_BANK);
            ((BatteryBlockEntity) h.getBlockEntity(battery)).setStored(BatteryBlockEntity.BANK_CAPACITY);
        });
        h.runAfterDelay(20 + IndustryMachine.ARC_TICKS + 40, () -> {
            var f = (IndustryMachine) h.getBlockEntity(furnace);
            check(f.getItem(1).is(ModItems.CONDUCTIVE_ALLOY) && f.getItem(1).getCount() == 3, "3 alloy: " + f.getItem(1) + " status " + f.statusKey()
                + " progress " + f.statusLine().getString());
            check(f.getItem(0).isEmpty(), "the ingot was used: " + f.getItem(0));
            long used = BatteryBlockEntity.BANK_CAPACITY - ((BatteryBlockEntity) h.getBlockEntity(battery)).stored();
            check(used >= (long) IndustryMachine.ARC_POWER * IndustryMachine.ARC_TICKS, "drew at least 96,000 E: " + used);
            check(f.statusKey().equals("no_input"), "then waits for input: " + f.statusKey());
            h.succeed();
        });
    }

    /** Regolith processor: oxygen appears only as regolith is used, and moves into the network's storage. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 700)
    public void regolithProcessorBakesOxygenOutOfRock(GameTestHelper h) {
        BlockPos proc = new BlockPos(2, 1, 2), battery = new BlockPos(1, 1, 2), tank = new BlockPos(3, 1, 2);
        h.setBlock(proc, ModBlocks.REGOLITH_PROCESSOR);
        h.setBlock(battery, ModBlocks.BATTERY);
        h.setBlock(tank, ModBlocks.OXYGEN_STORAGE_TANK);
        h.runAfterDelay(5, () -> {
            ((BatteryBlockEntity) h.getBlockEntity(battery)).setStored(BatteryBlockEntity.CAPACITY);
            ((IndustryMachine) h.getBlockEntity(proc)).setItem(0, new ItemStack(ModItems.LUNAR_REGOLITH, 2));
        });
        h.runAfterDelay(5 + 2 * IndustryMachine.REGOLITH_TICKS + 60, () -> {
            var p = (IndustryMachine) h.getBlockEntity(proc);
            var t = (OxygenStorageBlockEntity) h.getBlockEntity(tank);
            int total = t.o2Stored() + p.o2Stored();
            check(p.getItem(0).isEmpty(), "both loads used: " + p.getItem(0));
            check(total == 2 * IndustryMachine.REGOLITH_O2, "exactly 60 O2 per load: " + total);
            check(t.o2Stored() > 0, "moved into the storage tank: " + t.o2Stored());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void collectorAndCondenserNeedTheirWorlds(GameTestHelper h) {
        BlockPos col = new BlockPos(1, 1, 1), cryo = new BlockPos(3, 1, 1), battery = new BlockPos(2, 1, 1);
        h.setBlock(col, ModBlocks.ATMOSPHERIC_COLLECTOR);
        h.setBlock(cryo, ModBlocks.CRYO_CONDENSER);
        h.setBlock(battery, ModBlocks.BATTERY);
        h.runAfterDelay(5, () -> {
            ((BatteryBlockEntity) h.getBlockEntity(battery)).setStored(BatteryBlockEntity.CAPACITY);
            ((IndustryMachine) h.getBlockEntity(cryo)).setItem(0, new ItemStack(ModItems.CONDUCTIVE_ALLOY, 2));
        });
        h.runAfterDelay(40, () -> {
            check(!IndustryMachine.denseAtmosphere(h.getLevel()) && !IndustryMachine.frozen(h.getLevel()), "Earth is neither");
            check(((IndustryMachine) h.getBlockEntity(col)).statusKey().equals("wrong_place"), "collector refuses Earth's air");
            check(((IndustryMachine) h.getBlockEntity(cryo)).statusKey().equals("wrong_place"), "condenser refuses a warm world");
            h.succeed();
        });
    }

    /** One O₂ in a 2,000 O₂ room is not "pressurised": the room is breathable from the configured 30 %. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void habitatPressureStatesAreHonest(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 40, 0);
        for (int x = -12; x <= 12; x++) for (int z = -12; z <= 12; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        p.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 10.5);
        HabitatManager manager = HabitatManager.get(level);
        HabitatBuilder.Plan plan = HabitatBuilder.plan(level, p, new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false),
            ModuleType.ROOM, manager.modules());
        check(plan.valid(), "room fits: " + plan.problem());
        HabitatModule room = HabitatBuilder.build(level, p, plan);
        List<HabitatModule> habitat = manager.habitat(room);
        int capacity = manager.airCapacity(habitat);
        check(manager.status(level, room) == HabitatManager.Status.NO_OXYGEN, "sealed, no air");
        manager.addOxygen(habitat, 1);
        h.runAfterDelay(60, () -> {
            HabitatManager.Status s = manager.status(level, room);
            check(s == HabitatManager.Status.THIN_AIR, "1 O2 is thin air, not pressurised: " + s);
            check(!HabitatManager.breathable(s), "not breathable");
            manager.addOxygen(habitat, capacity * HabitatManager.breathablePercent() / 100);
            HabitatManager.Status s2 = manager.status(level, room);
            check(HabitatManager.breathable(s2) && s2 == HabitatManager.Status.PRESSURISED, "breathable from 30 %: " + s2);
            manager.addOxygen(habitat, capacity);
            check(manager.status(level, room) == HabitatManager.Status.FULL, "fully supplied: " + manager.status(level, room));
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void retiredBeaconSalvagesIntoItsParts(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.EMERGENCY_BEACON));
        var before = player.level().dimension();
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        check(player.level().dimension() == before, "no teleport");
        check(player.getInventory().countItem(ModItems.EMERGENCY_BEACON) == 0, "beacon used up");
        check(player.getInventory().countItem(Items.IRON_INGOT) == 4 && player.getInventory().countItem(Items.ENDER_PEARL) == 1, "parts back");
        check(com.starhaven.fabricator.FabricatorRecipes.byId("emergency_beacon").isEmpty()
            && com.starhaven.fabricator.FabricatorRecipes.byId("emergency_beacon_lunar").isEmpty(), "no recipes");
        h.succeed();
    }
}
