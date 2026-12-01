package com.starhaven.test;

import com.starhaven.data.DataVersions;
import com.starhaven.data.Migrations;
import com.starhaven.explore.ShelterPackItem;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.oxygen.OxygenDistributorBlockEntity;
import com.starhaven.oxygen.OxygenGrid;
import com.starhaven.oxygen.OxygenGrids;
import com.starhaven.oxygen.OxygenRefillStationBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.oxygen.OxygenTransfers;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.PlayerData;
import com.starhaven.survival.Suits;
import com.starhaven.vehicle.RoverEntity;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Stage 4: finite oxygen. Every transfer is checked for conservation (what leaves one store arrives in another), every
 * machine for the reasons it stops, and old data for a one-time, non-repeatable migration.
 */
public final class Stage4GameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void suitUp(Player p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
    }

    private static void setSuit(Player p, int units) {
        p.setAttached(ModAttachments.PLAYER, p.getAttachedOrCreate(ModAttachments.PLAYER).withSuitOxygen(units));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void suitTiersMatchTheBalanceTargets(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        suitUp(p);
        check(Oxygen.suitCapacity(p) == 300, "basic suit 5 min: " + Oxygen.suitCapacity(p));
        Suits.install(p, Suits.OXYGEN_RESERVE);
        check(Oxygen.suitCapacity(p) == 600, "improved suit 10 min: " + Oxygen.suitCapacity(p));
        Suits.install(p, Suits.LIFE_SUPPORT);
        check(Oxygen.suitCapacity(p) == 1200, "advanced suit 20 min: " + Oxygen.suitCapacity(p));
        var rover = ModEntities.ROVER.create(h.getLevel());
        var ship = ModEntities.SKYLARK.create(h.getLevel());
        var kestrel = ModEntities.KESTREL.create(h.getLevel());
        check(rover.oxygenCapacity() == 1800, "rover 30 min");
        check(ship.oxygenCapacity() == 3600 && kestrel.oxygenCapacity() == 7200, "Skylark 60 min, Kestrel 120 min");
        check(rover.oxygen() == 0 && ship.oxygen() == 0, "new craft are built with empty reservoirs");
        check(new com.starhaven.space.ShipStats(com.starhaven.space.ShipClass.WAYFARER, java.util.Set.of()).oxygenCapacity() == 10800, "Wayfarer 180 min");
        h.succeed();
    }

    /** Storage tank → refill station → suit and tank: exactly what the player gains leaves the network. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void refillStationConservesOxygen(GameTestHelper h) {
        BlockPos tankPos = new BlockPos(2, 1, 2), stationPos = new BlockPos(3, 1, 2);
        h.setBlock(tankPos, ModBlocks.OXYGEN_STORAGE_TANK);
        h.setBlock(stationPos, ModBlocks.OXYGEN_REFILL_STATION);
        var tank = (OxygenStorageBlockEntity) h.getBlockEntity(tankPos);
        check(tank.o2Put(1000) == 1000, "tank accepts 1000");
        ServerLevel level = h.getLevel();
        OxygenGrid grid = OxygenGrids.of(level).gridAt(level, h.absolutePos(stationPos));
        check(grid.stored() == 1000, "network sees the tank: " + grid.stored());
        ServerPlayer a = h.makeMockServerPlayerInLevel();
        suitUp(a);
        setSuit(a, 100);
        ItemStack portable = new ItemStack(ModItems.OXYGEN_TANK);
        a.getInventory().add(portable);
        var station = (OxygenRefillStationBlockEntity) h.getBlockEntity(stationPos);
        station.refill(level, a);
        check(Oxygen.total(a) == 600, "suit 300 + tank 300 after refilling: " + Oxygen.total(a));
        check(tank.o2Stored() == 500, "500 left the network: " + tank.o2Stored());
        // a second astronaut takes what is left, and no more
        ServerPlayer b = h.makeMockServerPlayerInLevel();
        suitUp(b);
        setSuit(b, 0);
        ItemStack big = new ItemStack(ModItems.HIGH_CAPACITY_OXYGEN_TANK);
        b.getInventory().add(big);
        station.refill(level, b);
        check(Oxygen.total(b) == 500 && tank.o2Stored() == 0, "the rest, exactly: " + Oxygen.total(b) + " / left " + tank.o2Stored());
        station.refill(level, b);
        check(Oxygen.total(b) == 500, "an empty network gives nothing");
        // the storage tank keeps its oxygen when broken (block entity -> item component)
        tank.o2Put(1234);
        DataComponentMap components = tank.collectComponents();
        check(Integer.valueOf(1234).equals(components.get(ModDataComponents.O2)), "broken tank item keeps 1234 O2: " + components.get(ModDataComponents.O2));
        h.succeed();
    }

    /** The generator stops without power, when its output has nowhere to go and when switched off. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void generatorStopsForEachReason(GameTestHelper h) {
        BlockPos genPos = new BlockPos(2, 1, 2), batteryPos = new BlockPos(1, 1, 2), tankPos = new BlockPos(3, 1, 2);
        h.setBlock(genPos, ModBlocks.OXYGEN_GENERATOR);
        h.runAfterDelay(10, () -> {
            var gen = (OxygenGeneratorBlockEntity) h.getBlockEntity(genPos);
            check(gen.airIntake(), "the GameTest world is Earth: air intake");
            check(gen.status() == OxygenGeneratorBlockEntity.Status.NO_POWER, "no power: " + gen.status());
            h.setBlock(batteryPos, ModBlocks.BATTERY);
            ((BatteryBlockEntity) h.getBlockEntity(batteryPos)).setStored(40_000);
            h.setBlock(tankPos, ModBlocks.OXYGEN_STORAGE_TANK);
        });
        h.runAfterDelay(70, () -> {
            var gen = (OxygenGeneratorBlockEntity) h.getBlockEntity(genPos);
            var tank = (OxygenStorageBlockEntity) h.getBlockEntity(tankPos);
            check(gen.status() == OxygenGeneratorBlockEntity.Status.RUNNING, "running with power: " + gen.status());
            check(tank.o2Stored() > 0, "output moved into the storage tank: " + tank.o2Stored());
            int made = tank.o2Stored() + gen.o2Stored();
            check(made > 0 && made <= 60 * 20 / 20 + 20, "about 20 O2 a second, never more: " + made);
            gen.toggle();
        });
        h.runAfterDelay(80, () -> {
            var gen = (OxygenGeneratorBlockEntity) h.getBlockEntity(genPos);
            check(gen.status() == OxygenGeneratorBlockEntity.Status.DISABLED, "switched off: " + gen.status());
            gen.toggle();
            h.setBlock(tankPos, Blocks.AIR);    // no storage: the buffer fills and the generator stops
            gen.o2Put(OxygenGeneratorBlockEntity.BUFFER);
        });
        h.runAfterDelay(90, () -> {
            var gen = (OxygenGeneratorBlockEntity) h.getBlockEntity(genPos);
            check(gen.status() == OxygenGeneratorBlockEntity.Status.FULL, "no room for the output: " + gen.status());
            check(OxygenGeneratorBlockEntity.waterValue(new ItemStack(ModItems.WATER_CANISTER)) == 0, "an empty canister gives no water");
            ItemStack can = new ItemStack(ModItems.WATER_CANISTER);
            com.starhaven.item.WaterCanisterItem.setWater(can, 3);
            check(OxygenGeneratorBlockEntity.waterValue(can) == 1, "a canister gives water a unit at a time");
            h.succeed();
        });
    }

    /** Distributor: the only way air enters a habitat; valves shut while the habitat is breached. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void distributorFillsAndRespectsBreaches(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 30, 0);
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
        BlockPos floor = ModuleLayout.toWorld(room.type, room.rotation, room.min, 3, 1, 3);
        level.setBlockAndUpdate(floor, ModBlocks.OXYGEN_STORAGE_TANK.defaultBlockState());
        level.setBlockAndUpdate(floor.east(), ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState());
        level.setBlockAndUpdate(floor.west(), ModBlocks.BATTERY.defaultBlockState());
        ((BatteryBlockEntity) level.getBlockEntity(floor.west())).setStored(40_000);
        var tank = (OxygenStorageBlockEntity) level.getBlockEntity(floor);
        tank.o2Put(3000);
        int start = 3000;
        h.runAfterDelay(100, () -> {
            int air = manager.oxygen(habitat), left = tank.o2Stored();
            check(air > 0, "distributor let air in: " + air);
            check(air + left == start, "conserved: habitat " + air + " + tank " + left + " = " + start);
            // breach the hull: valves close, the tank is not emptied into space
            level.setBlockAndUpdate(room.min.offset(0, 2, 2), Blocks.AIR.defaultBlockState());
            check(manager.status(level, room) == HabitatManager.Status.BREACH, "breached");
        });
        h.runAfterDelay(180, () -> {
            var dist = (OxygenDistributorBlockEntity) level.getBlockEntity(floor.east());
            check(dist.status() == OxygenDistributorBlockEntity.Status.SEALED_BREACH, "valves shut: " + dist.status());
            int left = tank.o2Stored();
            h.runAfterDelay(60, () -> {
                check(tank.o2Stored() == left, "nothing drawn while breached: " + left + " -> " + tank.o2Stored());
                h.succeed();
            });
        });
    }

    /** Ship reservoir: a poured tank moves into the cabin, breathing and suit top-ups move it out again. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void shipReservoirIsFinite(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        SkylarkEntity ship = ModEntities.SKYLARK.create(level);
        BlockPos at = h.absolutePos(new BlockPos(4, 1, 4));
        ship.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        level.addFreshEntity(ship);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        suitUp(p);
        ItemStack full = new ItemStack(ModItems.OXYGEN_TANK);
        Oxygen.setStored(full, 300);
        p.setItemInHand(InteractionHand.MAIN_HAND, full);
        ship.interact(p, InteractionHand.MAIN_HAND);
        check(ship.oxygen() == 300 && Oxygen.stored(full) == 0, "poured: ship " + ship.oxygen() + ", tank " + Oxygen.stored(full));
        p.startRiding(ship, true);
        check(Breathing.air(p) == Breathing.Air.COCKPIT, "cabin air while the reservoir has oxygen");
        setSuit(p, 200);
        int before = ship.oxygen() + Oxygen.total(p);
        int moved = OxygenTransfers.toPlayer(ship, p, 30);
        check(moved == 30 && ship.oxygen() + Oxygen.total(p) == before, "suit top-up conserves: moved " + moved);
        ship.takeOxygen(ship.oxygen());
        check(Breathing.air(p) != Breathing.Air.COCKPIT, "an empty reservoir is no cabin air (here: Earth's own air)");
        h.succeed();
    }

    /** Old saves: converted once, never twice, never into an instantly fatal state. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void legacyDataMigratesOnce(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        suitUp(p);
        // a pre-Stage-4 player: suit at 450 ticks (half of the old 45 s), no version
        p.setAttached(ModAttachments.PLAYER, new PlayerData(450, List.of(), List.of(), true, 0, DataVersions.LEGACY));
        ItemStack oldTank = new ItemStack(ModItems.OXYGEN_TANK);
        oldTank.set(ModDataComponents.OXYGEN, 1800);   // a full old tank (90 s in ticks)
        p.getInventory().add(oldTank);
        Migrations.player(p);
        PlayerData d = p.getAttachedOrCreate(ModAttachments.PLAYER);
        check(d.dataVersion() == DataVersions.CURRENT, "version recorded");
        check(d.suitOxygen() == 150, "half the old suit = half the new one: " + d.suitOxygen());
        ItemStack converted = p.getInventory().items.stream().filter(s -> s.is(ModItems.OXYGEN_TANK)).findFirst().orElseThrow();
        check(Oxygen.stored(converted) == 300 && !converted.has(ModDataComponents.OXYGEN), "full old tank -> full new tank: " + Oxygen.stored(converted));
        setSuit(p, 10);
        Migrations.player(p);
        check(Oxygen.suit(p) == 10, "migration never runs twice: " + Oxygen.suit(p));
        // an almost empty legacy suit still gets a safe minimum (half), once
        ServerPlayer q = h.makeMockServerPlayerInLevel();
        suitUp(q);
        q.setAttached(ModAttachments.PLAYER, new PlayerData(20, List.of(), List.of(), true, 0, DataVersions.LEGACY));
        Migrations.player(q);
        check(Oxygen.suit(q) == 150, "no instantly fatal state: " + Oxygen.suit(q));
        // a legacy shelter pack without any value was full
        check(ShelterPackItem.oxygen(new ItemStack(ModItems.EMERGENCY_SHELTER_PACK)) == ShelterPackItem.capacity(), "legacy full pack");
        // vehicles and ships: half a reservoir once, then exactly what was saved
        RoverEntity rover = ModEntities.ROVER.create(h.getLevel());
        CompoundTag legacy = new CompoundTag();
        rover.saveWithoutId(legacy);
        legacy.remove(DataVersions.KEY);
        legacy.remove("Oxygen");
        RoverEntity old = ModEntities.ROVER.create(h.getLevel());
        old.load(legacy);
        check(old.oxygen() == 900, "legacy rover starts half full: " + old.oxygen());
        old.takeOxygen(890);
        CompoundTag saved = new CompoundTag();
        old.saveWithoutId(saved);
        RoverEntity again = ModEntities.ROVER.create(h.getLevel());
        again.load(saved);
        check(again.oxygen() == 10, "saved value kept, no second grant: " + again.oxygen());
        SkylarkEntity ship = ModEntities.SKYLARK.create(h.getLevel());
        CompoundTag shipTag = new CompoundTag();
        ship.saveWithoutId(shipTag);
        shipTag.remove(DataVersions.KEY);
        SkylarkEntity oldShip = ModEntities.SKYLARK.create(h.getLevel());
        oldShip.load(shipTag);
        check(oldShip.oxygen() == 1800, "legacy Skylark starts half full: " + oldShip.oxygen());
        h.succeed();
    }
}
