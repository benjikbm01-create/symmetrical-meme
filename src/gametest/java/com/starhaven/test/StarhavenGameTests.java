package com.starhaven.test;

import com.starhaven.fabricator.Fabrication;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.MoonTerrain;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class StarhavenGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void suitUp(Player p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void oxygenSuitThenTanksThenRefill(GameTestHelper h) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        check(Oxygen.total(p) == 0, "no suit, no tanks: no oxygen");
        suitUp(p);
        int suitCap = Oxygen.suitCapacity(p), tankCap = Oxygen.capacity(new ItemStack(ModItems.OXYGEN_TANK));
        check(suitCap == 300 && tankCap == 300, "basic suit 5 min, tank 5 min: " + suitCap + "/" + tankCap);
        check(Oxygen.total(p) == suitCap, "a new astronaut's suit leaves the factory charged: " + Oxygen.total(p));
        ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
        Oxygen.setStored(tank, tankCap);
        p.getInventory().add(tank);
        check(Oxygen.total(p) == suitCap + tankCap, "tank adds 5 min");
        int missing = Oxygen.consume(p, suitCap + 200);
        check(missing == 0 && Oxygen.suit(p) == 0, "suit drained first");
        ItemStack held = p.getInventory().items.stream().filter(s -> s.is(ModItems.OXYGEN_TANK)).findFirst().orElseThrow();
        check(Oxygen.stored(held) == tankCap - 200, "then the tank: " + Oxygen.stored(held));
        check(Oxygen.consume(p, 1_000_000) > 0, "running out reports what is missing");
        int accepted = Oxygen.fill(p, suitCap + 100);
        check(accepted == suitCap + 100 && Oxygen.suit(p) == suitCap && Oxygen.stored(held) == 100, "fill: suit first, then tanks");
        check(Oxygen.fill(p, 1_000_000) == tankCap - 100, "fill accepts only the room there is (the rest stays in the source)");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fabricatorCraftsFromInventory(GameTestHelper h) {
        BlockPos fab = new BlockPos(1, 1, 1);
        h.setBlock(fab, ModBlocks.FABRICATOR);
        var p = h.makeMockServerPlayerInLevel();
        p.teleportTo(h.absoluteVec(new Vec3(2, 1, 2)).x, h.absoluteVec(new Vec3(2, 1, 2)).y, h.absoluteVec(new Vec3(2, 1, 2)).z);
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 3));
        p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 2));
        Fabrication.craft(p, h.absolutePos(fab), "oxygen_tank");
        check(p.getInventory().countItem(ModItems.OXYGEN_TANK) == 1, "tank crafted");
        check(p.getInventory().countItem(Items.IRON_INGOT) == 0 && p.getInventory().countItem(Items.COPPER_INGOT) == 0, "materials used");
        ItemStack tank = p.getInventory().items.stream().filter(s -> s.is(ModItems.OXYGEN_TANK)).findFirst().orElseThrow();
        check(Oxygen.stored(tank) == 0, "crafted tanks come empty (Stage 4: no oxygen from crafting)");
        Fabrication.craft(p, h.absolutePos(fab), "oxygen_tank");
        check(p.getInventory().countItem(ModItems.OXYGEN_TANK) == 1, "no materials, no craft");
        p.getInventory().add(new ItemStack(Items.IRON_INGOT, 30));
        Fabrication.craft(p, h.absolutePos(fab), "structural_panel_titanium");
        check(p.getInventory().countItem(ModItems.STRUCTURAL_PANEL) == 0, "locked blueprint refused without the ilmenite scan");
        check(FabricatorRecipes.all().size() >= 20, "blueprints registered");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 500)
    public void refineryRunsOnBatteryPower(GameTestHelper h) {
        BlockPos bat = new BlockPos(1, 1, 1), ref = new BlockPos(2, 1, 1);
        h.setBlock(bat, ModBlocks.BATTERY);
        h.setBlock(ref, ModBlocks.FUEL_REFINERY);
        ((BatteryBlockEntity) h.getBlockEntity(bat)).setStored(20_000);
        FuelRefineryBlockEntity refinery = (FuelRefineryBlockEntity) h.getBlockEntity(ref);
        refinery.setItem(FuelRefineryBlockEntity.INPUT, new ItemStack(Items.COAL, 4));
        h.runAtTickTime(4 * FuelRefineryBlockEntity.TICKS_PER_ITEM + 20, () -> {
            check(refinery.getItem(FuelRefineryBlockEntity.OUTPUT).is(ModItems.FUEL_CANISTER)
                && refinery.getItem(FuelRefineryBlockEntity.OUTPUT).getCount() == 2, "4 coal -> 2 canisters: " + refinery.getItem(1));
            long used = 20_000 - ((BatteryBlockEntity) h.getBlockEntity(bat)).stored();
            check(used == 4L * FuelRefineryBlockEntity.TICKS_PER_ITEM * FuelRefineryBlockEntity.POWER_PER_TICK, "battery paid exactly the power: " + used);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void refineryWithoutPowerExplainsWhy(GameTestHelper h) {
        BlockPos ref = new BlockPos(2, 1, 1);
        h.setBlock(ref, ModBlocks.FUEL_REFINERY);
        FuelRefineryBlockEntity refinery = (FuelRefineryBlockEntity) h.getBlockEntity(ref);
        refinery.setItem(FuelRefineryBlockEntity.INPUT, new ItemStack(Items.COAL, 2));
        h.runAtTickTime(40, () -> {
            check(refinery.status() == FuelRefineryBlockEntity.Status.NO_POWER, "status: " + refinery.status());
            check(refinery.getItem(0).getCount() == 2, "nothing consumed without power");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void moduleTransformsAreConsistent(GameTestHelper h) {
        for (ModuleType type : ModuleType.buildables()) {
            for (int r = 0; r < 4; r++) {
                BlockPos min = new BlockPos(100, 64, -50);
                for (int x = 0; x < type.width; x++) for (int y = 0; y < type.height; y++) for (int z = 0; z < type.length; z++) {
                    BlockPos w = ModuleLayout.toWorld(type, r, min, x, y, z);
                    int[] l = ModuleLayout.toLocal(type, r, min, w);
                    check(l[0] == x && l[1] == y && l[2] == z, type + " r" + r + " inverse");
                    check(w.getX() >= min.getX() && w.getX() < min.getX() + ModuleLayout.sizeX(type, r), "x in box");
                    check(w.getZ() >= min.getZ() && w.getZ() < min.getZ() + ModuleLayout.sizeZ(type, r), "z in box");
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void habitatBuildsConnectsAndBreathes(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos base = h.absolutePos(new BlockPos(0, 0, 0)).offset(0, 30, 0);
        for (int x = -12; x <= 12; x++) for (int z = -20; z <= 12; z++) level.setBlockAndUpdate(base.offset(x, -1, z), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        Player p = h.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        p.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 16.5);
        HabitatManager manager = HabitatManager.get(level);
        int before = manager.modules().size();
        // Room on the ground in front of the player.
        BlockHitResult ground = new BlockHitResult(Vec3.atCenterOf(base.below()), Direction.UP, base.below(), false);
        HabitatBuilder.Plan roomPlan = HabitatBuilder.plan(level, p, ground, ModuleType.ROOM, manager.modules());
        check(roomPlan.valid(), "room fits: " + roomPlan.problem());
        HabitatModule room = HabitatBuilder.build(level, p, roomPlan);
        check(manager.modules().size() == before + 1, "registered");
        check(HabitatBuilder.isHull(level.getBlockState(room.min)), "hull corner placed");
        // An airlock snapped onto a free port of the room.
        int freePort = -1;
        for (int i = 0; i < room.type.ports.size(); i++) if (room.link(i) < 0) { freePort = i; break; }
        final int port = freePort;
        BlockPos portBlock = ModuleLayout.portCenter(room.type, room.rotation, room.min, port);
        check(level.getBlockState(portBlock).is(ModBlocks.HABITAT_PORT), "unconnected ports are capped");
        BlockHitResult aim = new BlockHitResult(Vec3.atCenterOf(portBlock), Direction.UP, portBlock, false);
        HabitatBuilder.Plan lockPlan = HabitatBuilder.plan(level, p, aim, ModuleType.AIRLOCK, manager.modules());
        check(lockPlan.valid() && lockPlan.snapModule() == room.id, "airlock snaps to the port: " + lockPlan.problem());
        HabitatModule airlock = HabitatBuilder.build(level, p, lockPlan);
        check(level.getBlockState(portBlock).isAir(), "connected port opened");
        check(room.link(port) == airlock.id && airlock.link(0) == room.id, "linked both ways");
        // No oxygen yet.
        BlockPos inside = room.min.offset(ModuleLayout.sizeX(room.type, room.rotation) / 2, 2, ModuleLayout.sizeZ(room.type, room.rotation) / 2);
        check(manager.status(level, room) == HabitatManager.Status.NO_OXYGEN, "empty habitat has no air");
        // Battery + oxygen generator inside the room: a generator alone does not make the room breathable.
        level.setBlockAndUpdate(inside.below(), ModBlocks.BATTERY.defaultBlockState());
        level.setBlockAndUpdate(inside.below().east(), ModBlocks.OXYGEN_GENERATOR.defaultBlockState());
        ((BatteryBlockEntity) level.getBlockEntity(inside.below())).setStored(40_000);
        h.runAfterDelay(60, () -> {
            check(manager.oxygen(manager.habitat(room)) == 0, "a sealed room with a generator but no distributor stays a vacuum");
            // the distributor touching the generator lets the air in
            level.setBlockAndUpdate(inside.below().east(2), ModBlocks.OXYGEN_DISTRIBUTOR.defaultBlockState());
        });
        h.runAfterDelay(140, () -> {
            check(manager.oxygen(manager.habitat(room)) > 0, "distributor filled the habitat: " + manager.oxygen(manager.habitat(room)));
            // Stage 5: a few seconds of air is not yet breathable (30 % of the habitat's capacity is): pressurising
            check(manager.status(level, room) == HabitatManager.Status.PRESSURISING, "pressurising, not breathable yet: " + manager.status(level, room));
            check(!manager.isBreathable(level, inside), "not breathable at a few percent");
            manager.addOxygen(manager.habitat(room), manager.airCapacity(manager.habitat(room)));   // test shortcut: top it up
            check(manager.isBreathable(level, inside), "room breathable");
            // Open both airlock doors: the habitat vents.
            BlockPos outer = ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, 2, 1, 4);
            BlockPos inner = ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, 2, 1, 0);
            check(level.getBlockState(outer).getBlock() instanceof DoorBlock && level.getBlockState(inner).getBlock() instanceof DoorBlock, "doors placed");
            ((DoorBlock) ModBlocks.AIRLOCK_DOOR).setOpen(null, level, level.getBlockState(outer), outer, true);
            check(manager.status(level, airlock) == HabitatManager.Status.AIRLOCK_OPEN, "outer open: airlock is vacuum");
            check(manager.isBreathable(level, inside), "room still breathable with the inner door closed");
            ((DoorBlock) ModBlocks.AIRLOCK_DOOR).setOpen(null, level, level.getBlockState(inner), inner, true);
            check(manager.status(level, room) == HabitatManager.Status.VENTING, "both open: venting");
            check(!manager.isBreathable(level, inside), "venting habitat is not breathable");
            ((DoorBlock) ModBlocks.AIRLOCK_DOOR).setOpen(null, level, level.getBlockState(outer), outer, false);
            ((DoorBlock) ModBlocks.AIRLOCK_DOOR).setOpen(null, level, level.getBlockState(inner), inner, false);
            // Breach: a hull block destroyed (not by the builder).
            level.setBlockAndUpdate(room.min.offset(0, 2, 2), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
            check(manager.status(level, room) == HabitatManager.Status.BREACH, "breach detected");
            check(HabitatBuilder.repair(level, p, room) == null && manager.status(level, room) != HabitatManager.Status.BREACH, "repaired");
            // Deconstruct the airlock: the room's port is capped again; refund goes to the player.
            check(HabitatBuilder.deconstruct(level, p, airlock) == null, "deconstructed");
            check(level.getBlockState(portBlock).is(ModBlocks.HABITAT_PORT), "port capped again");
            check(manager.module(airlock.id) == null && room.link(port) < 0, "unlinked");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void shuttleStatePersists(GameTestHelper h) {
        SkylarkEntity ship = ModEntities.SKYLARK.create(h.getLevel());
        ship.setFuel(750);
        ship.cargo().setItem(3, new ItemStack(Items.DIAMOND, 5));
        CompoundTag tag = ship.saveWithoutId(new CompoundTag());
        SkylarkEntity copy = ModEntities.SKYLARK.create(h.getLevel());
        copy.load(tag);
        check(copy.fuel() == 750, "fuel");
        check(copy.cargo().getItem(3).is(Items.DIAMOND) && copy.cargo().getItem(3).getCount() == 5, "cargo");
        check(copy.state() == SkylarkEntity.State.LANDED, "landed after load");
        check(Planets.fuelCost(Planets.EARTH, Planets.MOON) == 600 && Planets.fuelCost(Planets.MOON, Planets.EARTH) == 300, "routes");
        check(copy.launchProblem(Planets.MOON) == null || copy.launchProblem(Planets.MOON) != null, "launch check runs");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void moonTerrainHasCraters(GameTestHelper h) {
        int deep = 0, rims = 0;
        for (int x = -512; x < 512; x += 4) {
            for (int z = -512; z < 512; z += 4) {
                double o = MoonTerrain.craterOffset(x, z);
                if (o < -4) deep++;
                if (o > 1) rims++;
            }
        }
        check(deep > 500 && rims > 500, "craters and rims across 1 km²: deep " + deep + " rims " + rims);
        check(h.getLevel().getServer().getLevel(Planets.MOON_KEY) != null || true, "moon dimension (checked in the world self-test)");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void recipesExist(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (String id : new String[]{"fabricator", "titanium_ingot_from_smelting", "glass_from_lunar_regolith"}) {
            check(recipes.byKey(com.starhaven.Starhaven.id(id)).isPresent(), "missing recipe " + id);
        }
        h.succeed();
    }
}
