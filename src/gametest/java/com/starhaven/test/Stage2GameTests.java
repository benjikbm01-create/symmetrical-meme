package com.starhaven.test;

import com.starhaven.block.MachineBlock;
import com.starhaven.discovery.Discoveries;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.CrystallizerBlockEntity;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.machine.ResearchStationBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.science.Sites;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Docks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Shipyard;
import com.starhaven.space.Upgrade;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.Suits;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Stage 2 mechanics, one at a time. The whole journey runs in WorldSelfTest phases 3 and 4. */
public final class Stage2GameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shipStatsAndUpgrades(GameTestHelper h) {
        SimpleContainer none = new SimpleContainer(3);
        ShipStats skylark = ShipStats.of(ShipClass.SKYLARK, new SimpleContainer(1));
        ShipStats kestrel = ShipStats.of(ShipClass.KESTREL, none);
        check(skylark.fuelCost(Planets.EARTH, Planets.MOON) == 600, "Stage 1 cost kept: " + skylark.fuelCost(Planets.EARTH, Planets.MOON));
        check(kestrel.fuelCost(Planets.EARTH, Planets.MOON) == 480, "Kestrel 20% lighter: " + kestrel.fuelCost(Planets.EARTH, Planets.MOON));
        check(skylark.fuelCost(Planets.EARTH_ORBIT, Planets.MOON) < skylark.fuelCost(Planets.EARTH, Planets.MOON), "orbital departures are cheaper");
        SimpleContainer fitted = new SimpleContainer(3);
        fitted.setItem(0, new ItemStack(ModItems.UPGRADE_FUEL_POD));
        fitted.setItem(1, new ItemStack(ModItems.UPGRADE_EFFICIENT_ENGINE));
        fitted.setItem(2, new ItemStack(ModItems.UPGRADE_CARGO_POD));
        ShipStats up = ShipStats.of(ShipClass.KESTREL, fitted);
        check(up.fuelCapacity() == 3600 && up.cargoSlots() == 36, "pod +50% fuel, cargo +9: " + up.fuelCapacity() + "/" + up.cargoSlots());
        check(up.fuelCost(Planets.EARTH, Planets.MOON) == 384, "efficient engine -20%: " + up.fuelCost(Planets.EARTH, Planets.MOON));
        fitted.setItem(2, new ItemStack(ModItems.UPGRADE_HEAT_SHIELD));
        check(ShipStats.of(ShipClass.KESTREL, fitted).wear(Planets.EARTH) < kestrel.wear(Planets.EARTH), "heat shield reduces wear");
        check(!Upgrade.BATTERY_PACK.fits(ShipClass.KESTREL) && Upgrade.BATTERY_PACK.fits(ShipClass.WAYFARER), "battery pack is for vessels");
        // A fuel pod cannot be taken out while the tanks hold more than the smaller capacity.
        SkylarkEntity k = ModEntities.KESTREL.create(h.getLevel());
        k.upgrades().setItem(0, new ItemStack(ModItems.UPGRADE_FUEL_POD));
        k.setFuel(3000);
        check(k.fuel() == 3000, "pod raises capacity: " + k.fuel());
        var player = h.makeMockServerPlayerInLevel();
        Shipyard.remove(player, k, 0);
        check(!k.upgrades().getItem(0).isEmpty() && k.fuel() == 3000, "pod stays while fuel exceeds base capacity");
        k.setFuel(2000);
        Shipyard.remove(player, k, 0);
        check(k.upgrades().getItem(0).isEmpty() && player.getInventory().countItem(ModItems.UPGRADE_FUEL_POD) == 1, "pod returned to the player");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void refineryFillsTankAndDockRefuels(GameTestHelper h) {
        BlockPos bat = new BlockPos(1, 1, 1), ref = new BlockPos(2, 1, 1), tank = new BlockPos(3, 1, 1);
        h.setBlock(bat, ModBlocks.BATTERY);
        h.setBlock(ref, ModBlocks.FUEL_REFINERY);
        h.setBlock(tank, ModBlocks.FUEL_STORAGE_TANK);
        ((BatteryBlockEntity) h.getBlockEntity(bat)).setStored(20_000);
        ((FuelRefineryBlockEntity) h.getBlockEntity(ref)).setItem(FuelRefineryBlockEntity.INPUT, new ItemStack(Items.COAL, 2));
        h.runAtTickTime(2 * FuelRefineryBlockEntity.TICKS_PER_ITEM + 10, () -> {
            FuelTankBlockEntity t = (FuelTankBlockEntity) h.getBlockEntity(tank);
            check(t.fuel() == 100, "refinery filled the touching tank directly: " + t.fuel());
            check(h.getLevel().getBlockState(h.absolutePos(tank)).getValue(com.starhaven.block.FuelTankBlock.LEVEL) == 1, "gauge shows fuel");
            t.add(1900);
            // A dock within 8 blocks sees the tank; a shuttle parked on its pad gets refuelled.
            BlockPos port = h.absolutePos(new BlockPos(1, 1, 4));
            ServerLevel level = h.getLevel();
            level.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
            var tanks = Docks.tanks(level, port);
            check(tanks.size() == 1 && Docks.fuelIn(tanks) == 2000, "dock sees 2,000 fuel in 1 tank");
            check(Docks.drain(tanks, 600) == 600 && Docks.fuelIn(tanks) == 1400, "drained exactly what was asked");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void researchStationUnlocks(GameTestHelper h) {
        BlockPos bat = new BlockPos(1, 1, 1), lab = new BlockPos(2, 1, 1);
        h.setBlock(bat, ModBlocks.BATTERY);
        h.setBlock(lab, ModBlocks.RESEARCH_STATION);
        ((BatteryBlockEntity) h.getBlockEntity(bat)).setStored(20_000);
        var player = h.makeMockServerPlayerInLevel();
        ResearchStationBlockEntity station = (ResearchStationBlockEntity) h.getBlockEntity(lab);
        station.createMenu(0, player.getInventory(), player); // opening the station makes you its researcher
        station.setItem(0, new ItemStack(ModItems.PROBE_DATA_CORE));
        check(!Discoveries.knows(player, Research.ORBITAL_CONSTRUCTION.id()), "not researched yet");
        h.runAtTickTime(ResearchStationBlockEntity.TICKS + 20, () -> {
            check(Discoveries.knows(player, Research.ORBITAL_CONSTRUCTION.id()), "research complete: " + station.status());
            check(station.getItem(0).isEmpty(), "sample consumed");
            check(Research.DEEP_SPACE.blocker(player) != null, "deep space still needs rover systems");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void crystallizerNeedsOrbit(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.BATTERY);
        h.setBlock(new BlockPos(2, 1, 1), ModBlocks.ORBITAL_CRYSTALLIZER);
        ((BatteryBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1))).setStored(20_000);
        CrystallizerBlockEntity c = (CrystallizerBlockEntity) h.getBlockEntity(new BlockPos(2, 1, 1));
        c.setItem(0, new ItemStack(ModItems.ANORTHOSITE, 2));
        h.runAtTickTime(20, () -> {
            check(c.status() == CrystallizerBlockEntity.Status.NOT_IN_ORBIT, "explains it needs orbit: " + c.status());
            check(c.getItem(0).getCount() == 2, "nothing consumed");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void hydroponicTrayGrowsCrops(GameTestHelper h) {
        BlockPos tray = new BlockPos(1, 1, 1);
        h.setBlock(tray, ModBlocks.HYDROPONIC_TRAY);
        check(Blocks.WHEAT.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(tray.above())), "wheat can be planted on a tray");
        h.setBlock(tray.above(), Blocks.CARROTS);
        h.getLevel().setBlockAndUpdate(h.absolutePos(tray.above()), Blocks.CARROTS.defaultBlockState());
        for (int i = 0; i < 200; i++) {
            h.getBlockState(tray).randomTick(h.getLevel(), h.absolutePos(tray), h.getLevel().random);
        }
        int age = h.getBlockState(tray.above()).getValue(net.minecraft.world.level.block.CropBlock.AGE);
        check(age > 0, "carrots grew on Earth (breathable): age " + age);
        check(h.getBlockState(tray).is(ModBlocks.HYDROPONIC_TRAY), "tray never turns to dirt");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void suitModuleExtendsOxygen(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        check(Oxygen.totalCapacity(p) == Oxygen.SUIT_CAPACITY, "plain suit 45 s");
        check(Suits.install(p, Suits.OXYGEN_RESERVE).equals("message.starhaven.module_installed"), "installed");
        check(Suits.install(p, Suits.OXYGEN_RESERVE).equals("message.starhaven.module_already"), "no duplicates");
        check(Oxygen.totalCapacity(p) == Oxygen.SUIT_CAPACITY + 1200, "reserve adds 60 s: " + Oxygen.totalCapacity(p));
        Suits.install(p, Suits.THERMAL_LINING);
        Suits.install(p, Suits.HELMET_LAMP);
        check(Suits.install(p, Suits.MANEUVERING_UNIT).equals("message.starhaven.module_full"), "three slots");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void newModulesSnapTogether(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 40, 0);
        for (int x = -20; x <= 20; x++) for (int z = -30; z <= 20; z++) level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        p.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 14.5);
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule cross = HabitatBuilder.build(level, p, HabitatBuilder.plan(level, p,
            new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false), ModuleType.CROSS_JUNCTION, manager.modules()));
        check(cross.type == ModuleType.CROSS_JUNCTION, "cross built");
        // A vertical connector snapped onto its north port: its second port is 5 blocks higher.
        int north = -1;
        for (int i = 0; i < cross.type.ports.size(); i++) if (ModuleLayout.rotate(cross.type.ports.get(i).side(), cross.rotation) == Direction.NORTH) north = i;
        BlockPos portBlock = ModuleLayout.portCenter(cross.type, cross.rotation, cross.min, north);
        HabitatBuilder.Plan plan = HabitatBuilder.plan(level, p, new BlockHitResult(Vec3.atCenterOf(portBlock), Direction.NORTH, portBlock, false),
            ModuleType.VERTICAL_CONNECTOR, 0, manager.modules());
        check(plan.valid(), "vertical connector fits: " + plan.problem());
        HabitatModule shaft = HabitatBuilder.build(level, p, plan);
        BlockPos upper = ModuleLayout.portCenter(shaft.type, shaft.rotation, shaft.min, 1);
        check(upper.getY() == portBlock.getY() + 5, "upper port 5 above: " + upper.getY() + " vs " + portBlock.getY());
        check(manager.habitat(cross).contains(shaft), "connected");
        boolean ladder = false;
        for (int y = 1; y < 9; y++) {
            for (BlockPos bp : BlockPos.betweenClosed(shaft.min.offset(1, y, 1), shaft.min.offset(3, y, 3))) {
                if (level.getBlockState(bp).is(Blocks.LADDER)) ladder = true;
            }
        }
        check(ladder, "ladder inside the shaft");
        // Taking it down refunds the ladders once (no duplicates on the floor).
        int before = p.getInventory().countItem(Items.LADDER);
        p.getAbilities().instabuild = false;
        HabitatBuilder.deconstruct(level, p, shaft);
        check(p.getInventory().countItem(Items.LADDER) == before + 4, "4 ladders refunded");
        check(level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, shaft.box().inflate(2)).isEmpty(), "no dropped ladders");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void anorthositeDropsWithAPickaxe(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, ModBlocks.ANORTHOSITE);
        var player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        check(player.hasCorrectToolForDrops(h.getBlockState(pos)), "iron pickaxe is the right tool");
        check(player.gameMode.destroyBlock(h.absolutePos(pos)), "mined");
        var drops = h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(h.absolutePos(pos)).inflate(2));
        check(drops.stream().anyMatch(e -> e.getItem().is(ModItems.ANORTHOSITE)), "anorthosite dropped: " + drops);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lunarSitesAreDeterministic(GameTestHelper h) {
        long seed = 12345L;
        Sites.Site a = Sites.siteOf(seed, 3, -2), b = Sites.siteOf(seed, 3, -2);
        check(a.equals(b), "same seed, same site");
        check(Sites.siteOf(seed, 0, 0).kind() == Sites.Kind.PROBE, "a probe in the first cell");
        check(Math.floorMod(a.x(), 16) == 8 && Math.floorMod(a.z(), 16) == 8, "anchored at a chunk centre");
        check(a.x() >= 3 * Sites.CELL && a.x() < 4 * Sites.CELL, "inside its cell");
        CompoundTag t = new CompoundTag();
        check(Destination.decode("moon").planet().equals("moon") && Destination.decode(Destination.station(Planets.EARTH_ORBIT).encode()).newStation(),
            "destinations round-trip (and Stage 1 saves decode)" + t);
        h.succeed();
    }
}
