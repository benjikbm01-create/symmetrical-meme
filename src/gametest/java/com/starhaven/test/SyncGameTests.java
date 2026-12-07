package com.starhaven.test;

import com.starhaven.automation.AutomationBlocks;
import com.starhaven.automation.SortingHubBlockEntity;
import com.starhaven.automation.StorageVaultBlockEntity;
import com.starhaven.block.BatteryBlock;
import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.block.MachineBlock;
import com.starhaven.capstone.DeepSpaceRelay;
import com.starhaven.creature.CreatureAnim;
import com.starhaven.creature.Wildlife;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.ProjectConsole;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.BlockEventClock;
import com.starhaven.obsidian.LightningHarvester;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.odyssey.OdysseyBlocks;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Stage 7J: the states that animations need reach clients (docs/assets/ASSET_MASTER_LIST.md "Code gaps", now empty).
 * Each check reads what a client would get: block states, the block-entity update tag, block events (recorded by the
 * block entity's {@link BlockEventClock} when the server processes them, exactly as on each watching client) and
 * entity events. The client renderers and the jetpack broadcast need a real client and are not covered here.
 */
public class SyncGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static BlockState facing(net.minecraft.world.level.block.Block block, Direction d) {
        return block.defaultBlockState().setValue(MachineBlock.FACING, d);
    }

    /** New block states load with harmless defaults (an old save has none of them). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void newBlockStatesHaveSafeDefaults(GameTestHelper h) {
        check(ObsidianBlocks.LIGHTNING_HARVESTER.defaultBlockState().getValue(BatteryBlock.CHARGE) == 0, "harvester charge 0");
        check(ModBlocks.DEEP_SPACE_RELAY.defaultBlockState().getValue(DeepSpaceRelay.MODE) == 0, "relay mode 0 (idle)");
        check(InfraBlocks.PROJECT_CONSOLE.defaultBlockState().getValue(ProjectConsole.PROGRESS) == 0, "console progress 0");
        BlockState reactor = OdysseyBlocks.REACTOR.defaultBlockState();
        check(!reactor.getValue(BlockStateProperties.LIT), "reactor off by default");
        check(reactor.getLightEmission() == 4 && reactor.setValue(BlockStateProperties.LIT, true).getLightEmission() == 9,
            "reactor glows 4 off, 9 running: " + reactor.getLightEmission());
        check(HydroponicTrayBlock.class.isInstance(ModBlocks.HYDROPONIC_TRAY)
            && ModBlocks.HYDROPONIC_TRAY.defaultBlockState().getValue(HydroponicTrayBlock.WATER) == 0, "tray reservoir empty");
        check(LightningHarvester.chargeStep(0) == 0 && LightningHarvester.chargeStep(1) == 1
            && LightningHarvester.chargeStep(LightningHarvester.CAPACITY) == 4
            && LightningHarvester.chargeStep(LightningHarvester.CAPACITY / 2) == 2, "charge in fifths");
        h.succeed();
    }

    /** A captured strike: one block event (the flash) and the charge bands at once. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void lightningHarvesterSendsTheStrikeAndItsCharge(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, facing(ObsidianBlocks.LIGHTNING_HARVESTER, Direction.NORTH));
        LightningHarvester lh = (LightningHarvester) h.getBlockEntity(at);
        check(LightningHarvester.strike(h.getLevel(), h.absolutePos(at)), "the strike is taken");
        check(h.getBlockState(at).getValue(BatteryBlock.CHARGE) == LightningHarvester.chargeStep(LightningHarvester.PER_STRIKE),
            "charge bands set on capture: " + h.getBlockState(at).getValue(BatteryBlock.CHARGE));
        h.runAfterDelay(2, () -> {
            long since = lh.events().ticksSince(h.getLevel(), BlockEventClock.FLASH);
            check(since <= 2, "the flash went out as a block event (" + since + " ticks ago)");
            h.succeed();
        });
    }

    /**
     * Batch b03: the Suit Refill Station's reel and screen flash play on the refill block event, fired exactly where the
     * station moves oxygen into a suit — not when the player is already full, and not when the network is empty.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void refillStationSendsTheRefillMoment(GameTestHelper h) {
        BlockPos tankAt = new BlockPos(1, 1, 1), at = new BlockPos(2, 1, 1);
        h.setBlock(tankAt, ModBlocks.OXYGEN_STORAGE_TANK);
        h.setBlock(at, facing(ModBlocks.OXYGEN_REFILL_STATION, Direction.NORTH));
        var tank = (com.starhaven.oxygen.OxygenStorageBlockEntity) h.getBlockEntity(tankAt);
        var station = (com.starhaven.oxygen.OxygenRefillStationBlockEntity) h.getBlockEntity(at);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_HELMET));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SPACESUIT_BOOTS));
        p.setAttached(com.starhaven.registry.ModAttachments.PLAYER, p.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER).withSuitOxygen(0));
        // an empty network: nothing moves, no event
        station.refill(h.getLevel(), p);
        h.runAfterDelay(2, () -> {
            check(station.events().ticksSince(h.getLevel(), BlockEventClock.FLASH) > 1000, "no refill, no event");
            check(tank.o2Put(1000) == 1000, "tank filled");
            station.refill(h.getLevel(), p);
            check(com.starhaven.survival.Oxygen.total(p) > 0, "the suit took oxygen: " + com.starhaven.survival.Oxygen.total(p));
            h.runAfterDelay(2, () -> {
                long since = station.events().ticksSince(h.getLevel(), BlockEventClock.FLASH);
                check(since <= 2, "the refill went out as a block event (" + since + " ticks ago)");
                check(station.events().param(BlockEventClock.FLASH) > 0, "with the amount: " + station.events().param(BlockEventClock.FLASH));
                long first = h.getLevel().getGameTime() - since;
                // already full: no second event
                h.runAfterDelay(5, () -> {
                    station.refill(h.getLevel(), p);
                    h.runAfterDelay(2, () -> {
                        check(h.getLevel().getGameTime() - station.events().ticksSince(h.getLevel(), BlockEventClock.FLASH) == first,
                            "a full suit sends no new event");
                        h.succeed();
                    });
                });
            });
        });
    }

    /** Batch b03: the tanks' sight strips show the synced {@code level} block state (0 empty, 1-4 quarters, rounded up). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 40)
    public void storageTankLevelFollowsItsOxygen(GameTestHelper h) {
        BlockPos small = new BlockPos(1, 1, 1), large = new BlockPos(3, 1, 1);
        h.setBlock(small, ModBlocks.OXYGEN_STORAGE_TANK);
        h.setBlock(large, ModBlocks.LARGE_OXYGEN_STORAGE_TANK);
        var a = (com.starhaven.oxygen.OxygenStorageBlockEntity) h.getBlockEntity(small);
        var b = (com.starhaven.oxygen.OxygenStorageBlockEntity) h.getBlockEntity(large);
        java.util.function.Function<BlockPos, Integer> lvl = rel -> h.getBlockState(rel).getValue(com.starhaven.oxygen.OxygenStorageBlock.LEVEL);
        check(lvl.apply(small) == 0 && lvl.apply(large) == 0, "empty tanks show level 0");
        a.o2Put(1);
        b.o2Put(b.o2Capacity() / 2);
        check(lvl.apply(small) == 1, "one unit lights the first segment: " + lvl.apply(small));
        check(lvl.apply(large) == 2, "half full shows 2: " + lvl.apply(large));
        a.o2Put(a.o2Capacity());
        b.o2Take(b.o2Capacity());
        check(lvl.apply(small) == 4 && lvl.apply(large) == 0, "full 4, emptied 0: " + lvl.apply(small) + " " + lvl.apply(large));
        h.succeed();
    }

    /** The Battery tells clients whether energy flows in or out (sent only when that changes). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void batteryFlowReachesClients(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        h.setBlock(at, ModBlocks.BATTERY);
        BatteryBlockEntity b = (BatteryBlockEntity) h.getBlockEntity(at);
        b.setStored(10_000);
        h.runAfterDelay(25, () -> {
            check(b.flow() == 0, "still at first: " + b.flow());
            b.charge(500);
            h.runAfterDelay(21, () -> {
                check(b.flow() == 1, "charging: " + b.flow());
                CompoundTag tag = b.getUpdateTag(h.getLevel().registryAccess());
                check(tag.getInt("Flow") == 1 && tag.getLong("Stored") == 10_500, "update tag: " + tag);
                check(b.getUpdatePacket() != null, "an update packet is sent");
                b.discharge(2_000);
                h.runAfterDelay(21, () -> {
                    check(b.flow() == -1, "discharging: " + b.flow());
                    h.succeed();
                });
            });
        });
    }

    /** Sorting Hub face modes are in the update tag; the Storage Vault flashes on a sort and counts open screens. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void hubModesAndVaultMomentsReachClients(GameTestHelper h) {
        BlockPos hubAt = new BlockPos(1, 1, 1);
        h.setBlock(hubAt, facing(AutomationBlocks.SORTING_HUB, Direction.NORTH));
        SortingHubBlockEntity hub = (SortingHubBlockEntity) h.getBlockEntity(hubAt);
        hub.setMode(Direction.EAST, 2);
        int[] modes = hub.getUpdateTag(h.getLevel().registryAccess()).getIntArray("Modes");
        check(modes.length == 6 && modes[Direction.EAST.ordinal()] == 2, "face modes in the update tag");

        BlockPos at = new BlockPos(3, 1, 1);
        h.setBlock(at, facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
        StorageVaultBlockEntity v = (StorageVaultBlockEntity) h.getBlockEntity(at);
        h.setBlock(at.east(), ModBlocks.BATTERY_BANK);
        ((BatteryBlockEntity) h.getBlockEntity(at.east())).setStored(100_000);
        ServerPlayer a = h.makeMockServerPlayerInLevel(), b = h.makeMockServerPlayerInLevel();
        v.startOpen(a);
        v.startOpen(b);
        check(v.openers() == 2, "two screens open: " + v.openers());
        v.stopOpen(a);
        check(v.openers() == 1, "one closed: " + v.openers());
        h.runAfterDelay(3, () -> {
            check(v.events().param(BlockEventClock.OPENERS) == 1, "watchers were told 1 open: " + v.events().param(BlockEventClock.OPENERS));
            check(v.sort(v.grid()), "sorted");
            check(h.getBlockState(at).getValue(MachineBlock.LIT), "the index panel lights on a sort");
            h.runAfterDelay(2, () -> check(v.events().ticksSince(h.getLevel(), BlockEventClock.FLASH) <= 2, "sort flash event"));
            h.runAfterDelay(StorageVaultBlockEntity.FLASH_TICKS + 3, () -> {
                check(!h.getBlockState(at).getValue(MachineBlock.LIT), "and goes dark again");
                h.succeed();
            });
        });
    }

    /** A landed bite is an entity event; the client clip runs 8 ticks. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void creatureStrikeIsAnEntityEvent(GameTestHelper h) {
        Mob mob = com.starhaven.creature.Creatures.type(com.starhaven.creature.HalcyonSpecies.CINDER_SKINK).create(h.getLevel());
        check(mob instanceof Wildlife, "a wildlife entity");
        CreatureAnim anim = ((Wildlife) mob).anim();
        check(!anim.striking() && anim.strike(0) == 0, "no strike yet");
        mob.handleEntityEvent(CreatureAnim.STRIKE_EVENT);
        check(anim.striking() && anim.strike(0) == 0, "the clip starts");
        for (int i = 0; i < 4; i++) anim.tick(mob, ((Wildlife) mob).species(), 0.1f, 0, false);
        check(Math.abs(anim.strike(0) - 0.5f) < 1e-4, "half way after 4 ticks: " + anim.strike(0));
        for (int i = 0; i < 5; i++) anim.tick(mob, ((Wildlife) mob).species(), 0.1f, 0, false);
        check(!anim.striking(), "and ends");
        h.succeed();
    }
}
