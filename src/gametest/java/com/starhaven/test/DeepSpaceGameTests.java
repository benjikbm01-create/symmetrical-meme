package com.starhaven.test;

import com.starhaven.deepspace.Anomalies;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.deepspace.DeepSpaceContent;
import com.starhaven.deepspace.DeepSpaceItems;
import com.starhaven.deepspace.DeepSpacePlaces;
import com.starhaven.deepspace.DeepSpacePlaces.Place;
import com.starhaven.deepspace.DeepSpaceSites;
import com.starhaven.deepspace.Hazards;
import com.starhaven.deepspace.HorizonArray;
import com.starhaven.deepspace.NebulaCollector;
import com.starhaven.deepspace.ShipLog;
import com.starhaven.deepspace.SitePlan;
import com.starhaven.deepspace.TidalZone;
import com.starhaven.discovery.Discoveries;
import com.starhaven.galaxy.DeepSpaceObservatory;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.survival.PlayerData;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

/**
 * Stage 6H (Deep Space): the places and how they are discovered, the site plans and their real generation, the loot, the
 * hazards (bounded and announced), the Nebula Gas Collector and the Horizon Array (only in their place, only with power),
 * Erebus' tidal zone and the anomalies. GameTests run in the Overworld: machine tests register their position in the
 * machine's {@code TEST_SITES} to stand in for their place (and say so); the generation test uses the real dimensions.
 */
public final class DeepSpaceGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /**
     * A real survival player joined to the test server (the helper's mock players always report creative, and every
     * hazard spares creative players). It is not ticked by a connection, so its spawn protection is cleared by hand;
     * it leaves the server when the test ends.
     */
    private static ServerPlayer player(GameTestHelper h, Vec3 rel) {
        var server = h.getLevel().getServer();
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
            new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "ds-test-" + (++joined)), false);
        ServerPlayer p = new ServerPlayer(server, h.getLevel(), cookie.gameProfile(), net.minecraft.server.level.ClientInformation.createDefault());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(GameType.SURVIVAL);
        try {
            var f = ServerPlayer.class.getDeclaredField("spawnInvulnerableTime");
            f.setAccessible(true);
            f.setInt(p, 0);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("spawn protection: " + e);
        }
        Vec3 abs = Vec3.atBottomCenterOf(h.absolutePos(BlockPos.ZERO)).add(rel).subtract(0.5, 0, 0.5);
        p.teleportTo(h.getLevel(), abs.x, abs.y, abs.z, 0, 0);
        p.setDeltaMovement(Vec3.ZERO);
        p.setAttached(ModAttachments.PLAYER, p.getAttachedOrCreate(ModAttachments.PLAYER).withRadiation(0));
        return p;
    }

    private static int joined;

    /** Removes this test's joined players (tests run side by side: only its own) and succeeds. */
    private static void done(GameTestHelper h, ServerPlayer... players) {
        for (ServerPlayer p : players) h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    private static void forget(ServerPlayer p) {
        PlayerData data = p.getAttachedOrCreate(ModAttachments.PLAYER);
        var list = new ArrayList<>(data.discoveries());
        list.removeIf(id -> id.startsWith("research_site_") || id.startsWith("visited_") || id.startsWith("anomaly_")
            || id.equals(DeepSpaceContent.DERELICT_SALVAGE) || id.equals(DeepSpaceContent.STATION_ARCHIVES));
        p.setAttached(ModAttachments.PLAYER, new PlayerData(data.suitOxygen(), list, data.hints(), data.welcomed(), 0, data.dataVersion()));
    }

    private static void power(GameTestHelper h, BlockPos at) {
        for (int i = 1; i <= 2; i++) {
            h.setBlock(at.east(i), ModBlocks.BATTERY_BANK);
            ((BatteryBlockEntity) h.getBlockEntity(at.east(i))).setStored(100_000);
        }
    }

    // ------------------------------------------------------------------ places and discovery

    @GameTest(template = EMPTY_STRUCTURE)
    public void deepSpacePlacesAreOrbitsInTheirSystems(GameTestHelper h) {
        Map<Planet, Planets.Star> stars = Map.of(DeepSpacePlaces.DERELICT_FIELD, Planets.SOL, DeepSpacePlaces.ABANDONED_STATION, Planets.HALCYON_STAR,
            DeepSpacePlaces.ELYSIAN_DERELICT, Planets.ELYSIAN_STAR, DeepSpacePlaces.EMBER_NEBULA, Planets.OBSIDIAN_STAR, DeepSpacePlaces.EREBUS, Planets.NYX_STAR);
        var server = h.getLevel().getServer();
        for (Planet p : DeepSpacePlaces.ALL) {
            check(Planets.ALL.contains(p), p.id() + " is in Planets.ALL");
            check(p.orbit() && !p.breathable() && p.gravity() == 0, p.id() + ": an orbit place (zero g, vacuum)");
            check(Planets.star(p) == stars.get(p), p.id() + " lies at " + stars.get(p).id());
            check(server.getResourceManager().getResource(com.starhaven.Starhaven.id("dimension/" + p.id() + ".json")).isPresent(),
                p.id() + ": its dimension file (generation is checked on a real server: runDeepSpaceCheck)");
            check(Planets.orbitOf(p) == p, p.id() + " is its own staging orbit");
            Place place = Place.of(p);
            check(place != null && place.research().equals("research_site_" + p.id()), p.id() + ": its discovery research");
            check(SurveyTargets.byId(p.id()).map(t -> t.kind() == SurveyTarget.Kind.ANOMALY && t.result().equals(place.research())).orElse(false),
                p.id() + ": an observatory anomaly survey teaches it");
        }
        // within a system it is a short hop; the outer belt is an interplanetary journey from Saturn
        check(Planets.fuelCost(Planets.NYX_ORBIT, DeepSpacePlaces.EREBUS) > 0 && !Planets.interstellar(Planets.NYX_ORBIT, DeepSpacePlaces.EREBUS),
            "Erebus is a hop from Nyx orbit");
        int belt = Planets.fuelCost(Planets.SATURN_ORBIT, DeepSpacePlaces.DERELICT_FIELD);
        check(belt > 900 && belt < 2000, "Saturn orbit to the outer belt: " + belt + " base fuel");
        check(Travel.ticks(Planets.SATURN_ORBIT, DeepSpacePlaces.DERELICT_FIELD) > 20 * 60 * 4, "a long journey out to the belt");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void placesAreHiddenUntilSurveyed(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        forget(p);
        var server = h.getLevel().getServer();
        ShipStats stats = new ShipStats(ShipClass.KESTREL, EnumSet.of(Upgrade.DEEP_SPACE_DRIVE));
        Travel.Ship ship = new Travel.Ship(stats, Planets.SATURN_ORBIT, 2400, 100, true, -1, true, p);
        check(Travel.options(server, ship).stream().noneMatch(o -> o.planet().equals("derelict_field")), "the belt graveyard is not listed before its survey");
        check(!DeepSpacePlaces.visibleTo(p, DeepSpacePlaces.DERELICT_FIELD) && DeepSpacePlaces.visibleTo(p, Planets.MARS),
            "hidden: deep space only");
        check(!DeepSpacePlaces.visibleTo(null, DeepSpacePlaces.EREBUS), "no pilot: hidden");
        DeepSpaceObservatory.teach(p, DeepSpaceContent.DERELICT_SURVEY);
        check(Discoveries.knows(p, Place.DERELICT_FIELD.research()), "the survey teaches the place");
        var opt = Travel.options(server, ship).stream().filter(o -> o.planet().equals("derelict_field")).findFirst();
        check(opt.isPresent() && opt.get().kind() == Travel.Kind.NEW_STATION, "now listed: found an outpost station there");
        check(opt.get().problem() == null, "a Kestrel with a Deep-Space Drive can make it from Saturn: " + opt.get().problem());
        check(Travel.options(server, ship).stream().noneMatch(o -> o.planet().equals("erebus_black_hole")), "Erebus still unknown");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void surveyChainIsGatedWithoutLuck(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        forget(p);
        check(SurveyTargets.all().size() <= 15, "the observatory menu syncs at most 15 targets");
        check(DeepSpaceContent.DERELICT_SURVEY.resolvable(p), "the belt survey needs only the observatory");
        check(!DeepSpaceContent.STATION_SURVEY.resolvable(p) && !DeepSpaceContent.ARK_SURVEY.resolvable(p)
            && !DeepSpaceContent.NEBULA_SURVEY.resolvable(p) && !DeepSpaceContent.EREBUS_SURVEY.resolvable(p), "the rest are locked at first");
        Discoveries.unlock(p, DeepSpaceContent.DERELICT_SALVAGE);
        check(DeepSpaceContent.STATION_SURVEY.resolvable(p) && !DeepSpaceContent.ARK_SURVEY.resolvable(p), "the flight recorders lead to the station");
        Discoveries.unlock(p, DeepSpaceContent.STATION_ARCHIVES);
        check(DeepSpaceContent.ARK_SURVEY.resolvable(p) && DeepSpaceContent.NEBULA_SURVEY.resolvable(p), "the archive leads to the ark and the nebula");
        check(!DeepSpaceContent.EREBUS_SURVEY.resolvable(p), "Erebus needs the decoded signal");
        Discoveries.unlock(p, Anomalies.SIGNAL);
        check(DeepSpaceContent.EREBUS_SURVEY.resolvable(p), "the signal leads to Erebus");
        // every calibration sample can be had before it is needed (from the sites or the Sun's system)
        check(DeepSpaceContent.STATION_SURVEY.calibration().get(0).get() == DeepSpaceItems.FLIGHT_RECORDER, "station: a flight recorder");
        check(DeepSpaceContent.EREBUS_SURVEY.calibration().get(0).get() == DeepSpaceItems.NEBULAR_GAS, "Erebus: nebular gas");
        check(SurveyTargets.isSample(new ItemStack(DeepSpaceItems.STATION_ARCHIVE)), "the archive goes in the sample slots");
        h.succeed();
    }

    // ------------------------------------------------------------------ the sites

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void sitePlansHaveRoomsLootLogsAndHazards(GameTestHelper h) {
        long seed = h.getLevel().getSeed();
        int logs = 0;
        Map<Place, List<BoundingBox>> boxes = new java.util.EnumMap<>(Place.class);
        for (DeepSpaceSites.Site s : DeepSpaceSites.ALL) {
            SitePlan plan = DeepSpaceSites.plan(s, seed);
            check(plan.size() > 0, s.id() + " has blocks");
            check(DeepSpaceSites.plan(s, seed) == plan, s.id() + ": the plan is cached (one per world)");
            BoundingBox b = plan.box();
            for (BoundingBox o : boxes.getOrDefault(s.place(), List.of())) check(!b.intersects(o), s.id() + " overlaps no other site of its place");
            boxes.computeIfAbsent(s.place(), k -> new ArrayList<>()).add(b);
            check(!b.intersects(new BoundingBox(-12, 92, -12, 12, 112, 12)), s.id() + " leaves the outpost station's spot free");
            check(Math.abs(b.getCenter().getX()) < 200 && Math.abs(b.getCenter().getZ()) < 200, s.id() + " lies within a spacewalk of the outpost spot");
            check(Vec3.atCenterOf(b.getCenter()).distanceTo(Vec3.atCenterOf(DeepSpaceSites.ARRIVAL)) < 260, s.id() + " lies near the Odyssey's berth");
            check(b.maxY() < DeepSpaceSites.ARRIVAL.getY() - 8, s.id() + " stays below the Odyssey's berth");
            logs += plan.count(DeepSpaceBlocks.SHIP_LOG);
            for (var t : plan.lootTables()) check(DeepSpaceSites.LOOT.contains(t.location().getPath().replace("chests/deep_space/", "")), s.id() + ": known loot " + t);
        }
        check(logs >= 18, "log terminals across the sites: " + logs);
        SitePlan bw = DeepSpaceSites.plan(DeepSpaceSites.byId("brightwater"), seed);
        check(bw.containers() >= 6 && bw.count(DeepSpaceBlocks.LIVERY_HULL) > 40 && bw.count(DeepSpaceBlocks.DERELICT_HULL) > 400,
            "Brightwater: holds of cargo, livery, plating (" + bw.containers() + " containers, " + bw.size() + " blocks)");
        SitePlan ln = DeepSpaceSites.plan(DeepSpaceSites.byId("lantern"), seed);
        check(ln.lootTables().contains(DeepSpaceSites.loot("derelict_science")) && ln.count(ModBlocks.TELESCOPE) == 1, "Lantern: labs and its sensor dome");
        SitePlan th = DeepSpaceSites.plan(DeepSpaceSites.byId("threshold"), seed);
        check(th.count(DeepSpaceBlocks.LEAKING_REACTOR_CORE) == 1 && th.count(DeepSpaceBlocks.ARC_CONDUIT) == 3 && th.count(DeepSpaceBlocks.HULL_BREACH) == 1
            && th.count(DeepSpaceBlocks.SIGNAL_SOURCE) == 1, "Threshold: one leak, three conduits, one breach, the signal");
        check(th.lootTables().contains(DeepSpaceSites.loot("station_archive")), "Threshold: the archive");
        SitePlan am = DeepSpaceSites.plan(DeepSpaceSites.byId("amaranth"), seed);
        check(am.lootTables().contains(DeepSpaceSites.loot("ark_seed_vault")) && am.count(DeepSpaceBlocks.CRYO_POD) >= 20, "Amaranth: the vault and the sleeper bay");
        check(DeepSpaceSites.plan(DeepSpaceSites.byId("erebus_watch"), seed).count(DeepSpaceBlocks.HORIZON_ARRAY) == 1, "Erebus Watch: its array");
        check(DeepSpaceSites.plan(DeepSpaceSites.byId("cinder_rig"), seed).count(DeepSpaceBlocks.NEBULA_GAS_COLLECTOR) == 1, "the rig: its collector");
        for (String a : List.of("gravity_eddy", "plasma_lattice", "strange_object")) {
            check(DeepSpaceSites.plan(DeepSpaceSites.byId(a), seed).size() > 1, a + " stands in its setting");
        }
        // whatever the world seed (weathering and tears are random), every research sample's container survives
        Map<String, String> samples = Map.of("brightwater", "derelict_bridge", "lantern", "derelict_science", "threshold", "station_archive",
            "amaranth", "ark_seed_vault", "erebus_watch", "erebus_watch", "cinder_rig", "nebula_rig");
        for (long sd = 0; sd < 40; sd++) {
            for (var e : samples.entrySet()) {
                SitePlan sp = DeepSpaceSites.plan(DeepSpaceSites.byId(e.getKey()), sd * 7919L + 13);
                check(sp.lootTables().contains(DeepSpaceSites.loot(e.getValue())), e.getKey() + " keeps its " + e.getValue() + " container (seed " + sd + ")");
            }
        }
        // the hazard logs stand outside the hazards they warn of
        BlockPos core = th.positions(DeepSpaceBlocks.LEAKING_REACTOR_CORE).get(0);
        double nearestLog = th.positions(DeepSpaceBlocks.SHIP_LOG).stream().mapToDouble(l -> Math.sqrt(l.distSqr(core))).min().orElse(0);
        check(nearestLog > Hazards.LEAK_RADIUS, "no log inside the dose radius (" + nearestLog + ")");
        h.succeed();
    }

    /**
     * The chunk-by-chunk placement of a plan (what the site feature does in every chunk of a deep-space place), here into
     * the test level: the anomaly settings and a container with its loot table land where planned, chunk by chunk.
     * (The GameTest server does not load the deep-space dimensions; runDeepSpaceCheck generates them for real.)
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void sitePlansArePlacedChunkByChunk(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(4, 6, 4));
        SitePlan plan = new SitePlan(origin, net.minecraft.world.level.block.Rotation.CLOCKWISE_90, 42L);
        com.starhaven.deepspace.Designs.lattice(plan);
        plan.container(0, -6, 2, ModBlocks.LOCKER.defaultBlockState(), DeepSpaceSites.loot("station_stores"));
        BoundingBox b = plan.box();
        int placed = 0;
        for (int cx = b.minX() >> 4; cx <= b.maxX() >> 4; cx++) for (int cz = b.minZ() >> 4; cz <= b.maxZ() >> 4; cz++) {
            placed += plan.placeIn(level, new net.minecraft.world.level.ChunkPos(cx, cz), 42L);
        }
        check(placed == plan.size(), "every planned block placed once (" + placed + "/" + plan.size() + ")");
        check(level.getBlockState(origin).is(DeepSpaceBlocks.PLASMA_LATTICE), "the lattice core at the origin");
        check(level.getBlockState(origin.above(4)).is(net.minecraft.world.level.block.Blocks.END_ROD), "its filaments");
        BlockPos locker = plan.world(0, -6, 2);
        check(level.getBlockEntity(locker) instanceof net.minecraft.world.RandomizableContainer c && c.getLootTable() != null,
            "the container got its loot table");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void lootTablesExistAndHoldTheirSamples(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Map<String, Item> guaranteed = Map.of("derelict_bridge", DeepSpaceItems.FLIGHT_RECORDER, "derelict_science", DeepSpaceItems.FLIGHT_RECORDER,
            "station_archive", DeepSpaceItems.STATION_ARCHIVE, "ark_seed_vault", DeepSpaceItems.ARK_SEED_CORE,
            "erebus_watch", ModItems.PHOTONIC_CRYSTAL, "nebula_rig", ModItems.SAMPLE_CANISTER);
        for (String name : DeepSpaceSites.LOOT) {
            LootTable table = server.reloadableRegistries().getLootTable(DeepSpaceSites.loot(name));
            check(table != LootTable.EMPTY, "loot table " + name);
            for (int roll = 0; roll < 5; roll++) {
                var items = table.getRandomItems(new LootParams.Builder(h.getLevel()).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                    .create(LootContextParamSets.CHEST));
                check(items.size() >= 2, name + " rolls supplies (" + items.size() + ")");
                Item must = guaranteed.get(name);
                if (must != null) check(items.stream().anyMatch(s -> s.is(must)), name + " always holds " + must);
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ hazards

    @GameTest(template = EMPTY_STRUCTURE)
    public void hazardRulesAreBoundedAndTelegraphed(GameTestHelper h) {
        check(Hazards.BREACH_WARN > Hazards.BREACH_PULL && Hazards.LEAK_WARN > Hazards.LEAK_RADIUS && Hazards.ARC_WARN > Hazards.ARC_RADIUS,
            "every warning ring is wider than its hazard");
        check(Hazards.breachPull(Hazards.BREACH_PULL + 0.1) == 0 && Hazards.breachPull(1) > Hazards.breachPull(5), "the pull ends at its radius");
        check(Hazards.leakDose(Hazards.LEAK_RADIUS + 0.1, false) == 0 && Hazards.leakDose(3, true) < Hazards.leakDose(3, false), "the dose ends at its radius, shielding cuts it");
        int warn = 0;
        for (int t = 0; t < Hazards.ARC_PERIOD; t++) if (Hazards.arcPhase(t).equals("warning")) warn++;
        check(warn == Hazards.ARC_WARN_TICKS && Hazards.arcPhase(Hazards.ARC_PERIOD - 1).equals("discharge")
            && Hazards.arcPhase(Hazards.ARC_PERIOD - 2).equals("warning"), "an arc is preceded by " + warn + " ticks of warning");
        check(TidalZone.band(TidalZone.WARN_X - 1) == 0 && TidalZone.band(TidalZone.WARN_X) == 1 && TidalZone.band(TidalZone.ZONE_X) == 2,
            "the tidal warning band comes before the zone");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void reactorLeakDosesOnlyWithinItsRadius(GameTestHelper h) {
        BlockPos core = new BlockPos(1, 2, 1);
        h.setBlock(core, DeepSpaceBlocks.LEAKING_REACTOR_CORE);
        ServerPlayer near = player(h, new Vec3(3.5, 1, 1.5));
        ServerPlayer far = player(h, new Vec3(10.5, 1, 1.5));
        h.runAfterDelay(90, () -> {
            int a = near.getAttachedOrCreate(ModAttachments.PLAYER).radiation(), b = far.getAttachedOrCreate(ModAttachments.PLAYER).radiation();
            check(a > 0, "the player 2 blocks from the core took a dose: " + a);
            check(b == 0, "the player 9 blocks away (warning ring only) took none: " + b);
            done(h, near, far);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void arcingConduitHitsOnlyCloseAndAfterWarning(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at, DeepSpaceBlocks.ARC_CONDUIT);
        ServerPlayer near = player(h, new Vec3(2.5, 1, 1.5));
        ServerPlayer far = player(h, new Vec3(5.5, 1, 1.5));
        h.runAfterDelay(Hazards.ARC_PERIOD + 10, () -> {
            check(near.getHealth() < near.getMaxHealth(), "an arc hit the player beside the conduit");
            check(far.getHealth() == far.getMaxHealth(), "the player 4 blocks away was not hit");
            done(h, near, far);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void breachDragsUnlessHoldingOnAndPanelSealsIt(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at, DeepSpaceBlocks.HULL_BREACH);
        ServerPlayer p = player(h, new Vec3(4.5, 1, 1.5));
        ServerPlayer holding = player(h, new Vec3(1.5, 1, 4.5));
        holding.setShiftKeyDown(true);
        ServerPlayer out = player(h, new Vec3(1.5, 1, 9.5));
        h.runAfterDelay(6, () -> {
            check(p.getDeltaMovement().x < -0.01, "the outflow drags the player toward the breach: " + p.getDeltaMovement());
            check(Math.abs(holding.getDeltaMovement().z) < 0.005, "a sneaking player holds on: " + holding.getDeltaMovement());
            check(Math.abs(out.getDeltaMovement().z) < 0.005, "nothing beyond the pull radius: " + out.getDeltaMovement());
            ServerPlayer fixer = player(h, new Vec3(2.5, 1, 1.5));
            fixer.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(ModItems.STRUCTURAL_PANEL));
            h.getLevel().getBlockState(h.absolutePos(at)).useItemOn(fixer.getMainHandItem(), h.getLevel(), fixer,
                net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(Vec3.atCenterOf(h.absolutePos(at)),
                    net.minecraft.core.Direction.EAST, h.absolutePos(at), false));
            check(h.getLevel().getBlockState(h.absolutePos(at)).is(DeepSpaceBlocks.DERELICT_HULL), "a panel seals the breach for good");
            check(fixer.getMainHandItem().isEmpty(), "the panel was used");
            done(h, p, holding, out, fixer);
        });
    }

    // ------------------------------------------------------------------ machines and Erebus

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void collectorWorksOnlyInTheNebulaAndOnlyWithPower(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, DeepSpaceBlocks.NEBULA_GAS_COLLECTOR);
        NebulaCollector c = (NebulaCollector) h.getBlockEntity(at);
        c.setItem(0, new ItemStack(ModItems.SAMPLE_CANISTER, 2));
        h.runAfterDelay(5, () -> {
            check(c.status().equals("wrong_place"), "the Overworld is not the nebula: " + c.status());
            NebulaCollector.TEST_SITES.put(abs, true);     // stand in for the Ember Nebula
        });
        h.runAfterDelay(10, () -> {
            check(c.status().equals("no_power"), "in the nebula, unpowered: " + c.status());
            power(h, at);
        });
        h.runAfterDelay(20, () -> check(c.status().equals("working"), "powered: " + c.status()));
        h.runAfterDelay(20 + NebulaCollector.TICKS / 4, () -> {
            NebulaCollector.TEST_SITES.put(abs, false);
        });
        h.runAfterDelay(25 + NebulaCollector.TICKS / 4, () -> {
            check(c.status().equals("no_sky"), "covered over, it stops: " + c.status());
            NebulaCollector.TEST_SITES.remove(abs);
            check(NebulaCollector.siteProblem(h.getLevel(), abs).equals("wrong_place"), "and nowhere but the nebula");
            check(c.getItem(1).isEmpty(), "no gas without the full collection time");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void horizonArrayObservesWithCrystalsAndPower(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, DeepSpaceBlocks.HORIZON_ARRAY);
        HorizonArray a = (HorizonArray) h.getBlockEntity(at);
        h.runAfterDelay(5, () -> {
            check(a.status().equals("wrong_place"), "only at Erebus: " + a.status());
            HorizonArray.TEST_SITES.put(abs, true);
        });
        h.runAfterDelay(10, () -> {
            check(a.status().equals("no_input"), "needs crystals: " + a.status());
            a.setItem(0, new ItemStack(ModItems.PHOTONIC_CRYSTAL, 2));
            power(h, at);
        });
        h.runAfterDelay(20, () -> {
            check(a.status().equals("working"), "observing: " + a.status());
            a.setProgressForTest(HorizonArray.ticks() - 2);
        });
        h.runAfterDelay(30, () -> {
            check(a.getItem(1).is(DeepSpaceItems.SINGULARITY_DATASET), "a dataset after the full observation");
            check(a.getItem(0).isEmpty(), "both crystals were used");
            HorizonArray.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void tidalZoneWarnsThenPushesBackAndHurts(GameTestHelper h) {
        ServerPlayer warned = player(h, Vec3.ZERO);
        warned.setPos(TidalZone.WARN_X + 10.5, 100, 0.5);
        warned.setDeltaMovement(Vec3.ZERO);
        ServerPlayer inside = player(h, Vec3.ZERO);
        inside.setPos(TidalZone.ZONE_X + 10.5, 100, 0.5);
        inside.setDeltaMovement(Vec3.ZERO);
        ServerLevel level = h.getLevel();
        for (int s = 0; s < TidalZone.GRACE + TidalZone.PERIOD + 1; s++) {
            TidalZone.tick(level, warned, true);
            TidalZone.tick(level, inside, true);
        }
        check(warned.getHealth() == warned.getMaxHealth() && warned.getDeltaMovement().x == 0, "the warning band only warns");
        check(inside.getDeltaMovement().x < 0, "the zone pushes back toward the station: " + inside.getDeltaMovement());
        check(inside.getHealth() < inside.getMaxHealth(), "staying in the zone hurts after the grace time");
        done(h, warned, inside);
    }

    // ------------------------------------------------------------------ anomalies

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void anomaliesShowThemselvesInTheirOwnWay(GameTestHelper h) {
        var lattice = DeepSpaceBlocks.PLASMA_LATTICE.defaultBlockState();
        check(Discoveries.of(lattice.setValue(Anomalies.ACTIVE, false)).map(d -> !d.id().startsWith("anomaly_")).orElse(true),
            "the lattice cannot be scanned between discharges");
        check(Discoveries.of(lattice.setValue(Anomalies.ACTIVE, true)).map(d -> d.id().equals("anomaly_plasma_lattice")).orElse(false),
            "the lattice scans mid-discharge");
        check(Discoveries.of(DeepSpaceBlocks.GRAVITY_EDDY.defaultBlockState()).map(d -> d.id().equals("anomaly_gravity_eddy")).orElse(false),
            "the eddy scans any time");
        check(Discoveries.of(DeepSpaceBlocks.SIGNAL_SOURCE.defaultBlockState().setValue(Anomalies.ACTIVE, true)).map(d -> d.id().equals(Anomalies.SIGNAL)).orElse(false),
            "the signal scans while transmitting");
        check(Anomalies.eddyPush(Anomalies.EDDY_RADIUS + 1, true)[0] == 0 && Anomalies.eddyPush(4, true)[0] > Anomalies.eddyPush(4, false)[0],
            "the eddy acts only within its radius, harder in a surge");
        // a real eddy: a loose item near it starts to circle
        BlockPos at = new BlockPos(1, 3, 1);
        h.setBlock(at, DeepSpaceBlocks.GRAVITY_EDDY);
        ItemEntity item = new ItemEntity(h.getLevel(), h.absolutePos(at).getX() + 4.5, h.absolutePos(at).getY() + 0.5, h.absolutePos(at).getZ() + 0.5,
            new ItemStack(ModItems.SALVAGED_COMPONENTS));
        item.setNoGravity(true);
        item.setDeltaMovement(Vec3.ZERO);
        h.getLevel().addFreshEntity(item);
        h.runAfterDelay(10, () -> {
            check(Math.abs(item.getDeltaMovement().z) > 0.005 || Math.abs(item.position().z - (h.absolutePos(at).getZ() + 0.5)) > 0.05,
                "the item is carried around the eddy: " + item.getDeltaMovement());
            item.discard();
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void logsAndAnchorsAndResearch(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        forget(p);
        ShipLog.read(p, 3);
        check(Discoveries.knows(p, "deep_log_3"), "reading a log records it");
        // the tether: near a site anchored, far away not
        long seed = h.getLevel().getSeed();
        DeepSpaceSites.Site bw = DeepSpaceSites.byId("brightwater");
        check(DeepSpaceSites.nearSite(Place.DERELICT_FIELD, seed, bw.origin().offset(-30, 0, 0), DeepSpaceContent.ANCHOR_RANGE), "beside the wreck: anchored");
        check(!DeepSpaceSites.nearSite(Place.DERELICT_FIELD, seed, new BlockPos(900, 100, 900), DeepSpaceContent.ANCHOR_RANGE), "far out: not");
        // research samples and their order
        check(com.starhaven.science.Research.forSample(new ItemStack(DeepSpaceItems.FLIGHT_RECORDER)) == com.starhaven.science.Research.DERELICT_SALVAGE,
            "flight recorder -> Derelict Salvage");
        check(com.starhaven.science.Research.SINGULARITY_PHYSICS.prerequisites.contains(DeepSpaceContent.NEBULAR_CHEMISTRY), "the observation needs nebular chemistry first");
        check(com.starhaven.fabricator.FabricatorRecipes.byId("nebula_gas_collector").map(r -> DeepSpaceContent.STATION_ARCHIVES.equals(r.requiresDiscovery())).orElse(false),
            "the collector's blueprint comes from the station archive");
        check(com.starhaven.fabricator.FabricatorRecipes.byId("horizon_array").isPresent(), "the array can be built too");
        h.succeed();
    }
}
