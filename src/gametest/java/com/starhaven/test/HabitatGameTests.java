package com.starhaven.test;

import com.starhaven.block.MachineBlock;
import com.starhaven.construction.AtmosphereControllerBlockEntity;
import com.starhaven.construction.ConstructionBlocks;
import com.starhaven.construction.RoomPurposes;
import com.starhaven.construction.RoomPurposes.Purpose;
import com.starhaven.construction.StationServices;
import com.starhaven.data.DataVersions;
import com.starhaven.environment.EnvironmentEvents;
import com.starhaven.environment.EnvironmentState;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.habitat.RoomScan;
import com.starhaven.habitat.Rooms;
import com.starhaven.odyssey.OdysseyLook;
import com.starhaven.registry.ModBlocks;
import com.starhaven.space.ShipClass;
import com.starhaven.space.VesselRecord;
import com.starhaven.survival.Breathing;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import java.util.UUID;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Stage 7H: hand-built rooms (sealing, leaks, hatches, persistence), room purposes and what they give, environmental
 * events (warnings first, shelter, no events while nobody is there, the game rule, meteors never breaking blocks), the
 * Odyssey's lighting, and loading data written before 7H. The real-server run is {@code runHabitatCheck}.
 */
public class HabitatGameTests implements FabricGameTest {

    private static final String FIELD = "starhaven:automation_field";
    /** The test room: a hull shell from (2,1,2) to (8,5,8); inside 5 × 3 × 5 = 75 blocks of air. */
    private static final BlockPos CONTROLLER = new BlockPos(5, 3, 2);
    private static final int VOLUME = 75;

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /** Builds the hull shell with an Atmosphere Controller in its north wall, screen facing into the room. */
    private static AtmosphereControllerBlockEntity buildRoom(GameTestHelper h) {
        for (int x = 2; x <= 8; x++) {
            for (int y = 1; y <= 5; y++) {
                for (int z = 2; z <= 8; z++) {
                    boolean shell = x == 2 || x == 8 || y == 1 || y == 5 || z == 2 || z == 8;
                    h.setBlock(new BlockPos(x, y, z), shell ? ConstructionBlocks.HULL_PANEL.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
        h.setBlock(CONTROLLER, ConstructionBlocks.ATMOSPHERE_CONTROLLER.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        return (AtmosphereControllerBlockEntity) h.getBlockEntity(CONTROLLER);
    }

    private static void forget(GameTestHelper h, AtmosphereControllerBlockEntity c) {
        if (c.module() >= 0) Rooms.forget(h.getLevel(), c.module());
        RoomPurposes.invalidate();
    }

    private static void hatch(GameTestHelper h, BlockPos lower, boolean open) {
        BlockState s = ConstructionBlocks.AIRLOCK_HATCH.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.OPEN, open);
        h.setBlock(lower, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        h.setBlock(lower.above(), s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    // ------------------------------------------------------------------ rooms

    @GameTest(template = FIELD, timeoutTicks = 200)
    public void handBuiltRoomSealsLeaksAndHatches(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        AtmosphereControllerBlockEntity c = buildRoom(h);
        try {
            HabitatManager manager = HabitatManager.get(level);
            Rooms.Check r = c.check(level);
            check(r.kind() == RoomScan.Kind.SEALED, "a closed shell seals: " + r.kind());
            HabitatModule room = c.room(level);
            check(room != null && room.type == ModuleType.SEALED_ROOM, "the controller keeps a room module");
            check(room.room().volume() == VOLUME, "75 blocks of air: " + room.room().volume());
            check(room.capacity() == VOLUME * 10, "10 O2 per block of air: " + room.capacity());
            check(h.getBlockState(CONTROLLER).getValue(MachineBlock.LIT), "a sealed room lights the controller");
            check(manager.status(level, room) == HabitatManager.Status.NO_OXYGEN, "sealed but empty: " + manager.status(level, room));

            // a gap in the wall: open, with a trail to it; the room is kept but not breathable
            h.setBlock(new BlockPos(8, 3, 5), Blocks.AIR);
            r = c.check(level);
            check(r.kind() == RoomScan.Kind.OPEN, "a gap opens the room: " + r.kind());
            check(!r.path().isEmpty(), "the leak trail leads out");
            check(c.room(level) == room && !room.room().sealed(), "the room is kept, unsealed");
            check(manager.status(level, room) == HabitatManager.Status.UNSEALED, "status: " + manager.status(level, room));
            check(!h.getBlockState(CONTROLLER).getValue(MachineBlock.LIT), "an open room darkens the controller");

            // a Pressure Window closes it again
            h.setBlock(new BlockPos(8, 3, 5), ConstructionBlocks.PRESSURE_WINDOW);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "a Pressure Window seals");

            // an Airlock Hatch: airtight closed, open when open
            hatch(h, new BlockPos(8, 2, 6), false);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "a closed hatch seals");
            hatch(h, new BlockPos(8, 2, 6), true);
            check(c.check(level).kind() == RoomScan.Kind.OPEN, "an open hatch lets the air out");
            hatch(h, new BlockPos(8, 2, 6), false);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "closing it seals again");

            // leaves never seal (the not_airtight tag), glass does
            h.setBlock(new BlockPos(5, 5, 5), Blocks.OAK_LEAVES);
            check(c.check(level).kind() == RoomScan.Kind.OPEN, "leaves do not seal");
            h.setBlock(new BlockPos(5, 5, 5), Blocks.GLASS);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "glass seals");

            // facing into a wall: blocked
            h.setBlock(new BlockPos(5, 3, 3), ConstructionBlocks.HULL_PANEL);
            check(c.check(level).kind() == RoomScan.Kind.BLOCKED, "a controller facing a wall is blocked");
            h.setBlock(new BlockPos(5, 3, 3), Blocks.AIR);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "sealed again");
        } finally {
            forget(h, c);
        }
        check(c.room(level) == null, "removing the controller forgets the room");
        h.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200)
    public void roomStateSurvivesSaveAndLoad(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        AtmosphereControllerBlockEntity c = buildRoom(h);
        try {
            c.check(level);
            HabitatModule room = c.room(level);
            HabitatManager manager = HabitatManager.get(level);
            manager.fit(room, HabitatModule.Plating.RADIATION);
            CompoundTag saved = manager.save(new CompoundTag(), level.registryAccess());
            HabitatModule copy = HabitatManager.fromTag(saved, level.registryAccess()).module(room.id);
            check(copy != null && copy.room() != null, "the room is saved with its shape");
            check(copy.room().sealed() && copy.room().volume() == VOLUME, "sealed, 75 blocks after loading");
            check(copy.room().controller.equals(h.absolutePos(CONTROLLER)), "its controller is kept");
            check(copy.has(HabitatModule.Plating.RADIATION), "its plating is kept");
            // an open room stays open after a restart (until its controller looks again)
            h.setBlock(new BlockPos(2, 3, 5), Blocks.AIR);
            c.check(level);
            saved = manager.save(new CompoundTag(), level.registryAccess());
            copy = HabitatManager.fromTag(saved, level.registryAccess()).module(room.id);
            check(!copy.room().sealed(), "an open room loads open");
            // the controller remembers its room
            CompoundTag be = c.saveWithFullMetadata(level.registryAccess());
            check(be.getInt("Room") == room.id, "the controller saves its room id");
        } finally {
            forget(h, c);
        }
        h.succeed();
    }

    /** Power and oxygen blocks that were full cubes before their shaped models (b01/b02/b03 art) still seal a wall they are built into,
     * so a room an older world sealed with one does not start leaking after the update. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void shapedPowerBlocksStillSealWalls(GameTestHelper h) {
        String[] ids = {"battery", "battery_bank", "fuel_cell_generator",
            "oxygen_storage_tank", "large_oxygen_storage_tank", "oxygen_distributor", "oxygen_refill_station"};     // + batch b03
        for (int i = 0; i < ids.length; i++) {
            net.minecraft.world.level.block.Block b = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(com.starhaven.Starhaven.id(ids[i]));
            check(b != net.minecraft.world.level.block.Blocks.AIR, ids[i] + " is registered");
            BlockPos rel = new BlockPos(i, 1, 0);
            h.setBlock(rel, b.defaultBlockState());
            BlockPos abs = h.absolutePos(rel);
            check(!h.getLevel().getBlockState(abs).isCollisionShapeFullBlock(h.getLevel(), abs), ids[i] + " is shaped (the tag is what seals it)");
            check(RoomScan.seals(h.getLevel(), abs, h.getLevel().getBlockState(abs)), ids[i] + " keeps air in");
        }
        h.succeed();
    }

    /** A store written before 7H (DataVersion 4, no rooms) loads with the same meaning; a room without its shape is dropped. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void habitatDataFromBefore7HLoadsUnchanged(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CompoundTag old = new CompoundTag();
        ListTag modules = new ListTag();
        CompoundTag prefab = new CompoundTag();
        prefab.putInt("Id", 7);
        prefab.putString("Type", "room");
        prefab.putInt("Rot", 1);
        prefab.put("Min", NbtUtils.writeBlockPos(new BlockPos(100, 70, 100)));
        prefab.putIntArray("Links", new int[]{-1, -1, -1, -1});
        prefab.putInt("Oxygen", 1234);
        prefab.putInt("Plating", HabitatModule.Plating.PRESSURE.bit());
        modules.add(prefab);
        CompoundTag broken = new CompoundTag();   // a hand-built room whose shape went missing (hand-edited data)
        broken.putInt("Id", 8);
        broken.putString("Type", "sealed_room");
        broken.put("Min", NbtUtils.writeBlockPos(new BlockPos(0, 70, 0)));
        modules.add(broken);
        old.put("Modules", modules);
        old.putInt("NextId", 9);
        old.putInt("StarhavenDataVersion", DataVersions.FINITE_OXYGEN);
        HabitatManager loaded = HabitatManager.fromTag(old, level.registryAccess());
        HabitatModule m = loaded.module(7);
        check(m != null && m.type == ModuleType.ROOM && m.room() == null, "a prefab module loads as before, with no room shape");
        check(m.oxygen() == 1234 && m.has(HabitatModule.Plating.PRESSURE), "its air and plating are kept");
        check(loaded.module(8) == null, "a room without a shape is dropped (its controller measures it again)");
        check(DataVersions.CURRENT >= DataVersions.FINITE_OXYGEN, "7H adds optional data only (the 7K bump is for spacecraft)");

        // vessel records without a look are as built; a look survives save and load
        CompoundTag v = new CompoundTag();
        v.putInt("Id", 3);
        v.putString("Name", "Test");
        v.putString("Class", ShipClass.ODYSSEY.name().toLowerCase());
        v.putInt("Cell", 5);
        v.putString("Dimension", "minecraft:overworld");
        VesselRecord record = VesselRecord.load(v, level.registryAccess());
        check(record.look == 0, "an older Odyssey record has the built look");
        check(!record.save(level.registryAccess()).contains("Look"), "the built look writes nothing");
        record.look = OdysseyLook.next(OdysseyLook.next(0, OdysseyLook.HANGAR), OdysseyLook.BERTHS);
        VesselRecord again = VesselRecord.load(record.save(level.registryAccess()), level.registryAccess());
        check(again.look == record.look, "the look survives a restart");
        check(OdysseyLook.theme(again.look, OdysseyLook.CABIN) == 0 && OdysseyLook.theme(again.look, OdysseyLook.HANGAR) == 1
            && OdysseyLook.theme(again.look, OdysseyLook.BERTHS) == 1, "one step per zone");
        int look = 0;
        for (int i = 0; i < OdysseyLook.THEMES.length; i++) look = OdysseyLook.next(look, OdysseyLook.CABIN);
        check(OdysseyLook.theme(look, OdysseyLook.CABIN) == 0, "the themes cycle back to white");
        h.succeed();
    }

    // ------------------------------------------------------------------ purposes and services

    @GameTest(template = FIELD, timeoutTicks = 200)
    public void roomPurposesFollowTheFurniture(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        AtmosphereControllerBlockEntity c = buildRoom(h);
        try {
            c.check(level);
            HabitatModule room = c.room(level);
            RoomPurposes.invalidate();
            check(RoomPurposes.survey(level, room).purposes().isEmpty(), "an empty room has no purpose");

            // living quarters: a bunk, a seat and a cabinet
            h.setBlock(new BlockPos(3, 2, 7), ModBlocks.BUNK);
            h.setBlock(new BlockPos(4, 2, 7), ModBlocks.CHAIR);
            h.setBlock(new BlockPos(5, 2, 7), ConstructionBlocks.STORAGE_CABINET);
            // a laboratory: a Research Station and a Science Desk
            h.setBlock(new BlockPos(7, 2, 7), ModBlocks.RESEARCH_STATION);
            h.setBlock(new BlockPos(7, 2, 6), ConstructionBlocks.SCIENCE_DESK);
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "furniture does not open the room");
            RoomPurposes.invalidate();
            RoomPurposes.Survey s = RoomPurposes.survey(level, room);
            check(s.is(Purpose.LIVING), "bunk + seat + cabinet = living quarters: " + s);
            check(s.is(Purpose.RESEARCH), "station + desk = laboratory: " + s);
            check(!s.is(Purpose.WORKSHOP) && !s.is(Purpose.GREENHOUSE) && !s.is(Purpose.OBSERVATION), "nothing else yet: " + s);

            BlockPos station = h.absolutePos(new BlockPos(7, 2, 7));
            check(RoomPurposes.has(level, station, Purpose.RESEARCH), "the station stands in a laboratory");
            check(StationServices.researchBonus(level, station) == (level.getGameTime() % 2 == 0 ? 1 : 0), "1.5 × research on the surface");
            check(StationServices.researchBonus(level, h.absolutePos(new BlockPos(12, 1, 12))) == 0, "no bonus outside");

            // a workshop: a Fabricator with storage; within 12 blocks of a port it is a repair bay
            h.setBlock(new BlockPos(3, 2, 3), ModBlocks.FABRICATOR);
            c.check(level);
            RoomPurposes.invalidate();
            check(RoomPurposes.survey(level, room).is(Purpose.WORKSHOP), "fabricator + storage = workshop");
            check(StationServices.fabricatorBonus(level, h.absolutePos(new BlockPos(3, 2, 3))) == (level.getGameTime() % 3 == 0 ? 1 : 0),
                "the workshop speeds an Auto-Fabricator up by a third");
            check(StationServices.repairBay(level, h.absolutePos(new BlockPos(12, 1, 5))) == room, "a port beside it gets a repair bay");
            check(StationServices.repairBay(level, h.absolutePos(new BlockPos(5, 1, 40))) == null, "a far port does not");

            // a greenhouse: four Hydroponic Trays
            for (int x = 3; x <= 6; x++) h.setBlock(new BlockPos(x, 2, 5), ModBlocks.HYDROPONIC_TRAY);
            c.check(level);
            RoomPurposes.invalidate();
            check(RoomPurposes.survey(level, room).is(Purpose.GREENHOUSE), "four trays = greenhouse");
            check(StationServices.greenhouse(level, h.absolutePos(new BlockPos(4, 2, 5))), "trays there grow faster");

            // an observation deck: windows in a quarter of the walls (two whole walls here)
            for (int y = 2; y <= 4; y++) {
                for (int z = 3; z <= 7; z++) {
                    h.setBlock(new BlockPos(2, y, z), ConstructionBlocks.PRESSURE_WINDOW);
                    h.setBlock(new BlockPos(8, y, z), ConstructionBlocks.PRESSURE_WINDOW);
                }
            }
            check(c.check(level).kind() == RoomScan.Kind.SEALED, "windows seal");
            RoomPurposes.invalidate();
            s = RoomPurposes.survey(level, room);
            check(s.is(Purpose.OBSERVATION), "30 windows of " + s.walls() + " wall blocks = observation deck");

            // living quarters: a rest on the bunk heals fully
            ServerPlayer p = h.makeMockServerPlayerInLevel();
            p.setGameMode(GameType.SURVIVAL);
            p.setHealth(4);
            StationServices.rested(p, h.absolutePos(new BlockPos(3, 2, 7)));
            check(p.getHealth() == p.getMaxHealth() && p.hasEffect(MobEffects.REGENERATION), "rested in quarters");
            p.setHealth(4);
            p.removeAllEffects();
            StationServices.rested(p, h.absolutePos(new BlockPos(12, 1, 12)));
            check(p.getHealth() == 4, "a bunk outside quarters gives no extra");
        } finally {
            forget(h, c);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ environmental events

    /** Runs {@code body} with the test level standing in for a world with flares and meteors, then clears everything. */
    private static void inEventWorld(ServerLevel level, Runnable body) {
        EnvironmentEvents.testWorld = level.dimension();
        try {
            EnvironmentEvents.clear(level);
            body.run();
        } finally {
            EnvironmentEvents.clear(level);
            EnvironmentEvents.testWorld = null;
        }
    }

    /** A survival-mode player in the level (the mock helper's player is always creative, which events leave alone). */
    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "habitat-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        return p;
    }

    @GameTest(template = FIELD, timeoutTicks = 200, skyAccess = true)
    public void eventsWarnFirstAndFlaresHarmNobody(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = survivalPlayer(h);
        AtmosphereControllerBlockEntity c = buildRoom(h);
        try {
            c.check(level);
            HabitatModule room = c.room(level);
            check(!EnvironmentEvents.flares(level), "no flares on Earth");
            float health = p.getHealth();
            inEventWorld(level, () -> {
                EnvironmentState state = EnvironmentEvents.state(level);
                check(EnvironmentEvents.start(level, EnvironmentEvents.Kind.SOLAR_FLARE), "a flare can start here");
                check(state.phase() == EnvironmentEvents.Phase.WARNING && state.left() == EnvironmentEvents.FLARE_WARNING_S,
                    "a flare begins with a " + EnvironmentEvents.FLARE_WARNING_S + " s warning");
                check(EnvironmentEvents.solarFactor(level) == 1, "nothing happens during the warning");
                for (int i = 0; i < EnvironmentEvents.FLARE_WARNING_S; i++) EnvironmentEvents.step(level, true);
                check(state.phase() == EnvironmentEvents.Phase.ACTIVE, "then it arrives: " + state.phase());
                check(EnvironmentEvents.solarFactor(level) == 0, "solar panels trip off");
                // radiation removed (DECISIONS 113): out in the open under the flare, nothing happens to a person
                p.teleportTo(h.absolutePos(new BlockPos(12, 1, 12)).getX() + 0.5, h.absolutePos(new BlockPos(12, 1, 12)).getY(),
                    h.absolutePos(new BlockPos(12, 1, 12)).getZ() + 0.5);
                check(EnvironmentEvents.exposedToSky(p), "the player stands under the open sky");
                for (int i = 0; i < EnvironmentEvents.FLARE_ACTIVE_S; i++) EnvironmentEvents.step(level, true);
                check(p.getHealth() == health && p.getActiveEffects().isEmpty() && !p.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER)
                    .hasSeenHint("radiation"), "a whole flare in the open: no harm, no effect (" + p.getHealth() + ", " + p.getActiveEffects() + ")");
                check(state.phase() == EnvironmentEvents.Phase.NONE && EnvironmentEvents.solarFactor(level) == 1, "the flare passes");
                check(state.untilNext() >= EnvironmentEvents.GAP_MIN_S, "the next one is at least 45 min of presence away");
            });
        } finally {
            p.server.getPlayerList().remove(p);
            forget(h, c);
        }
        h.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 100)
    public void noEventsWithoutPlayersOrWithTheRuleOff(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        inEventWorld(level, () -> {
            EnvironmentState state = EnvironmentEvents.state(level);
            long clock = state.clock();
            for (int i = 0; i < 600; i++) EnvironmentEvents.step(level, false);
            check(state.clock() == clock && state.phase() == EnvironmentEvents.Phase.NONE, "nobody here: the clock stands still");
            // a warning in progress also waits for someone to be there
            EnvironmentEvents.start(level, EnvironmentEvents.Kind.METEOR_SHOWER);
            int left = state.left();
            for (int i = 0; i < 100; i++) EnvironmentEvents.step(level, false);
            check(state.left() == left, "an event does not run on while nobody is there");
            EnvironmentEvents.clear(level);
            // the game rule off: no new event however long someone stays
            GameRules.BooleanValue rule = level.getGameRules().getRule(EnvironmentEvents.RULE);
            rule.set(false, level.getServer());
            try {
                clock = state.clock();
                for (int i = 0; i < 600; i++) EnvironmentEvents.step(level, true);
                check(state.clock() == clock && state.phase() == EnvironmentEvents.Phase.NONE, "rule off: nothing starts");
            } finally {
                rule.set(true, level.getServer());
            }
            // with someone there and the rule on, time passes
            EnvironmentEvents.step(level, true);
            check(state.clock() == clock + 1, "someone here: the clock runs");
        });
        h.succeed();
    }

    @GameTest(template = FIELD, timeoutTicks = 200, skyAccess = true)
    public void meteorsNeverBreakBlocksOrHitHabitats(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        AtmosphereControllerBlockEntity c = buildRoom(h);
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        try {
            c.check(level);
            // a little "base" of placed blocks and an animal beside the strike point
            for (int x = 13; x <= 15; x++) for (int z = 13; z <= 15; z++) h.setBlock(new BlockPos(x, 1, z), Blocks.COBBLESTONE);
            BlockPos strike = h.absolutePos(new BlockPos(14, 1, 14));
            Pig pig = h.spawn(EntityType.PIG, new BlockPos(15, 2, 14));
            pig.setNoAi(true);
            float health = pig.getHealth();
            int before = solid(level, strike.offset(-8, -1, -8), strike.offset(1, 6, 1));
            check(EnvironmentEvents.impact(level, strike.getX(), strike.getZ(), null), "a meteor strikes open ground");
            check(solid(level, strike.offset(-8, -1, -8), strike.offset(1, 6, 1)) == before, "no block broken or placed");
            check(pig.getHealth() < health || pig.isDeadOrDying(), "something standing beside the strike is hurt");
            // never within 4 blocks of a habitat
            BlockPos nearRoom = h.absolutePos(new BlockPos(10, 1, 5));
            check(!EnvironmentEvents.impact(level, nearRoom.getX(), nearRoom.getZ(), null), "no strike beside a habitat");
            // a roof keeps you out of reach
            BlockPos inside = h.absolutePos(new BlockPos(5, 2, 5));
            p.teleportTo(inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5);
            check(!EnvironmentEvents.exposedToSky(p), "inside a room no meteor can reach you");
        } finally {
            forget(h, c);
        }
        h.succeed();
    }

    private static int solid(ServerLevel level, BlockPos a, BlockPos b) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(a, b)) if (!level.getBlockState(p).isAir()) n++;
        return n;
    }
}
