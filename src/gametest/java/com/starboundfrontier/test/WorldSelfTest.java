package com.starboundfrontier.test;

import com.mojang.authlib.GameProfile;
import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.block.FuelDepotBlockEntity;
import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.navigation.NavigationService;
import com.starboundfrontier.registry.SBBlocks;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.dock.DockingClampBlock;
import com.starboundfrontier.interior.Interiors;
import com.starboundfrontier.ship.ShipExterior;
import com.starboundfrontier.ship.ShipMenus;
import com.starboundfrontier.ship.ShipPanelMenu;
import com.starboundfrontier.ship.ShipTravel;
import com.starboundfrontier.ship.SpacecraftEntity;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.travel.Destination;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FuelDepotRegistry;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.api.systems.GravityApi;
import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.api.systems.TemperatureApi;
import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.handlers.SpaceStationHandler;
import earth.terrarium.adastra.common.handlers.base.SpaceStation;
import earth.terrarium.adastra.common.registry.ModBlocks;
import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.adastra.common.registry.ModItems;
import earth.terrarium.common_storage_lib.context.impl.ModifyOnlyContext;
import earth.terrarium.common_storage_lib.energy.EnergyApi;
import earth.terrarium.common_storage_lib.fluid.FluidApi;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * End-to-end self test on a <em>real</em> dedicated-server world (Ad Astra's planet and orbit dimensions exist, unlike
 * in the GameTest server). Enabled with {@code -Dstarbound.selftest=phase1|phase2}; see {@code ./gradlew runSelfTest}.
 * <ul>
 *     <li><b>phase1</b>: survival journey Earth surface &rarr; owned Earth-orbit station (real Ad Astra countdown and
 *     ascent), orbital refit, station &rarr; Moon, emergency beacon; then leaves a named, fitted, fuelled rocket, a
 *     fuel depot and a charged console in the world and saves.</li>
 *     <li><b>phase2</b>: after a full server restart, verifies all of that state was restored from disk.</li>
 * </ul>
 * Results are written to {@code report-<phase>.txt} in the run directory.
 */
public final class WorldSelfTest implements ModInitializer {

    private static final ResourceLocation MOON = ResourceLocation.fromNamespaceAndPath("ad_astra", "moon");
    private static final BlockPos PAD = new BlockPos(8, 200, 8);
    private static final BlockPos PERSIST_PAD = new BlockPos(24, 200, 8);
    private static final BlockPos CREW = new BlockPos(56, 200, 8);
    private static final BlockPos FREIGHT = new BlockPos(56, 200, -40);
    private static final Path CREWED_FILE = Path.of("selftest-crewed.txt");

    private final List<String> report = new ArrayList<>();
    private final Deque<Step> steps = new ArrayDeque<>();
    private int failures;
    private int waited;
    private MinecraftServer server;
    private String phase;

    // State shared between steps
    private ServerPlayer pilot;
    private Rocket rocket;
    private long launchFuel;
    private long expectedBurn;
    private ChunkPos stationChunk;

    private record Step(String name, BooleanSupplier until, Runnable action, int timeout) {}

    @Override
    public void onInitialize() {
        phase = System.getProperty("starbound.selftest", "");
        if (phase.isEmpty()) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            if (phase.equals("phase1")) planPhase1();
            else planPhase2();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> tick());
    }

    // ------------------------------------------------------------------ step machinery

    private void run(String name, Runnable action) {
        steps.add(new Step(name, () -> true, action, 0));
    }

    private void await(String name, BooleanSupplier until, int timeout, Runnable then) {
        steps.add(new Step(name, until, then, timeout));
    }

    private void tick() {
        if (server == null || steps.isEmpty()) return;
        Step step = steps.peek();
        try {
            if (!step.until().getAsBoolean()) {
                if (++waited > step.timeout()) {
                    fail(step.name(), "timed out after " + step.timeout() + " ticks");
                    steps.clear();
                    finish();
                }
                return;
            }
            steps.poll();
            int took = waited;
            waited = 0;
            step.action().run();
            pass(step.name() + (took > 0 ? " (" + took + " ticks)" : ""));
        } catch (Throwable t) {
            if (steps.peek() == step) steps.poll(); // the step may already have been dequeued before its action ran
            waited = 0;
            fail(step.name(), t.toString());
            StarboundFrontier.LOG.error("[selftest] step failed", t);
            if (step.name().startsWith("!")) steps.clear();
        }
        if (steps.isEmpty()) finish();
    }

    private void pass(String what) {
        report.add("PASS  " + what);
        StarboundFrontier.LOG.info("[selftest] PASS {}", what);
    }

    private void fail(String what, String why) {
        failures++;
        report.add("FAIL  " + what + " -- " + why);
        StarboundFrontier.LOG.error("[selftest] FAIL {} -- {}", what, why);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private void note(String text) {
        report.add("      " + text);
        StarboundFrontier.LOG.info("[selftest] {}", text);
    }

    private void finish() {
        report.add(failures == 0 ? "RESULT: ALL PASSED" : "RESULT: " + failures + " FAILURE(S)");
        try {
            Files.write(Path.of("report-" + phase + ".txt"), report);
        } catch (IOException e) {
            StarboundFrontier.LOG.error("Could not write self-test report", e);
        }
        int code = failures == 0 ? 0 : 3;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(120_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "selftest-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    // ------------------------------------------------------------------ helpers

    private ServerLevel level(ResourceKey<Level> key) {
        ServerLevel level = server.getLevel(key);
        check(level != null, "dimension " + key.location() + " missing");
        return level;
    }

    private ServerPlayer makePilot(ServerLevel level, BlockPos at) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "sbf-pilot"), false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        player.setGameMode(GameType.SURVIVAL);
        player.teleportTo(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 2.5, 0, 0);
        return player;
    }

    /** Force-loads the chunk at {@code pos} so entities placed there are immediately visible and ticking. */
    private static void forceLoad(ServerLevel level, BlockPos pos) {
        ChunkPos c = new ChunkPos(pos);
        level.setChunkForced(c.x, c.z, true);
    }

    private void awaitTicking(String name, java.util.function.Supplier<ServerLevel> level, java.util.function.Supplier<BlockPos> pos) {
        await(name, () -> level.get().isPositionEntityTicking(pos.get()), 200, () -> {});
    }

    private static void platform(ServerLevel level, BlockPos center, int radius) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                level.setBlockAndUpdate(center.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
    }

    private static Rocket deploy(ServerPlayer player, ServerLevel level, BlockPos pad, ItemStack rocketItem) {
        level.setBlockAndUpdate(pad, ModBlocks.LAUNCH_PAD.get().defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, rocketItem);
        rocketItem.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pad), Direction.UP, pad, false)));
        List<Rocket> found = level.getEntitiesOfClass(Rocket.class, new AABB(pad).inflate(2));
        check(found.size() == 1, "expected exactly one rocket on the pad, found " + found.size());
        return found.getFirst();
    }

    private static ItemStack rocketItemFromLander(ServerPlayer player) {
        check(player.getVehicle() instanceof Lander, "pilot should be in an Ad Astra lander, is in " + player.getVehicle());
        Lander lander = (Lander) player.getVehicle();
        // Ad Astra forbids leaving a lander above the atmosphere line; bring it down as a landing would.
        lander.setPos(lander.getX(), 150, lander.getZ());
        ItemStack stack = lander.inventory().getItem(0).copy();
        lander.inventory().setItem(0, ItemStack.EMPTY);
        player.stopRiding();
        check(!player.isPassenger(), "pilot climbed out of the landed lander");
        lander.discard();
        return stack;
    }

    private static long itemFuel(ItemStack rocketItem) {
        var tank = new ModifyOnlyContext(rocketItem).find(FluidApi.ITEM);
        return tank == null ? -1 : FluidAmounts.toMillibuckets(tank.getAmount(0));
    }

    private void launch() {
        launchFuel = FlightController.fuelMb(rocket);
        expectedBurn = FlightController.estimate(rocket, SpacecraftHolder.of(rocket).sbf$getFlightPlan().destination()).orElseThrow().fuel();
        check(rocket.consumeFuel(true), "enough fuel for the plan");
        rocket.initiateLaunchSequence(); // Ad Astra's own ignition: countdown, then ascent; burns via our consumeFuel hook
        check(FlightController.fuelMb(rocket) == launchFuel - expectedBurn, "ignition must burn exactly the planned " + expectedBurn + " mB");
    }

    /**
     * Player-piloted vehicles are client-authoritative in Minecraft: the server only moves a rocket whose pilot is a
     * local player. The mock pilot has no client, so the harness applies the movement Ad Astra's flightTick requested,
     * exactly as the pilot's client would. Everything else (countdown, ascent speed, atmosphere exit, travel state,
     * arrival) is the real server logic.
     */
    private boolean flyAndCheck(BooleanSupplier arrived) {
        if (rocket != null && rocket.isAlive() && rocket.hasLaunched()) {
            rocket.move(net.minecraft.world.entity.MoverType.SELF, rocket.getDeltaMovement());
        }
        if (rocket != null && rocket.isAlive() && server.getTickCount() % 100 == 0) {
            note(String.format("  flight: y=%.0f launching=%s launched=%s transit=%d", rocket.getY(), rocket.isLaunching(),
                rocket.hasLaunched(), SpacecraftHolder.of(rocket).sbf$getTransitTicks()));
        }
        return arrived.getAsBoolean();
    }

    // ------------------------------------------------------------------ phase 1

    private void planPhase1() {
        run("!environment: Ad Astra dimensions and survival systems", () -> {
            ServerLevel moon = level(ResourceKey.create(Registries.DIMENSION, MOON));
            level(Planet.EARTH_ORBIT);
            level(Planet.MARS);
            check(OxygenApi.API.hasOxygen(server.overworld()), "Earth has oxygen");
            check(!OxygenApi.API.hasOxygen(moon), "Moon has no oxygen");
            check(TemperatureApi.API.getTemperature(moon) < 0, "Moon is cold");
            note(String.format("Ad Astra gravity: Earth %.2f, Moon %.2f, orbit %.2f", GravityApi.API.getGravity(server.overworld()),
                GravityApi.API.getGravity(moon), GravityApi.API.getGravity(level(Planet.EARTH_ORBIT))));
        });

        run("!setup: force-load the Earth test site", () -> {
            forceLoad(server.overworld(), PAD);
            forceLoad(server.overworld(), PERSIST_PAD);
        });
        awaitTicking("Earth test site entity-ticking", () -> server.overworld(), () -> PAD);

        run("!setup: launch pad, fuel depot and shipyard console on Earth", () -> {
            ServerLevel earth = server.overworld();
            platform(earth, PAD, 5);
            pilot = makePilot(earth, PAD);
            rocket = deploy(pilot, earth, PAD, new ItemStack(ModItems.TIER_2_ROCKET.get()));
            rocket.setCustomName(Component.literal("Pathfinder"));
            check(SpacecraftHolder.of(rocket).sbf$getFuelCapacity() == 6_000, "stock Tier 2 capacity");
            earth.setBlockAndUpdate(PAD.east(3), SBBlocks.FUEL_DEPOT.defaultBlockState());
            earth.setBlockAndUpdate(PAD.west(3), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState());
        });

        run("ground shipyard: auxiliary tank installs, vacuum engine refused", () -> {
            ServerLevel earth = server.overworld();
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) earth.getBlockEntity(PAD.west(3));
            EnergyApi.BLOCK.find(earth, PAD.west(3), Direction.UP).insert(30_000, false);
            check(console.findRocket() == rocket, "console sees the rocket");
            ShipyardMenu menu = ShipyardMenu.server(1, pilot.getInventory(), console, new com.starboundfrontier.spacecraft.RocketTarget(rocket), rocket);
            check(!menu.slots.get(0).mayPlace(new ItemStack(SBItems.VACUUM_ENGINE)), "vacuum engine is orbital-only");
            menu.slots.get(1).set(new ItemStack(SBItems.AUXILIARY_FUEL_TANK));
            menu.removed(pilot);
            check(SpacecraftHolder.of(rocket).sbf$getFuelCapacity() == 8_500, "capacity after refit is 8,500");
            check(console.energy().getStoredAmount() == 30_000 - ShipyardRules.GROUND_OPERATION_ENERGY, "energy charged");
        });

        run("depot: filled through the pipe/transfer API", () -> {
            var tank = FluidApi.BLOCK.find(server.overworld(), PAD.east(3), Direction.UP);
            long in = tank.insert(FluidResource.of(ModFluids.FUEL.get()), FluidAmounts.toPlatformAmount(20_000), false);
            check(FluidAmounts.toMillibuckets(in) == 20_000, "depot accepted 20,000 mB");
        });

        await("depot: refuels the rocket on the pad to its new capacity", () -> FlightController.fuelMb(rocket) >= 8_500, 400, () -> {
            FuelDepotBlockEntity depot = (FuelDepotBlockEntity) server.overworld().getBlockEntity(PAD.east(3));
            check(FlightController.fuelMb(rocket) == 8_500, "rocket full at 8,500");
            check(depot.fuelMb() == 20_000 - 8_500, "depot down by exactly what was delivered: " + depot.fuelMb());
        });

        run("!station: construct an owned Earth-orbit station with a landing deck and depot", () -> {
            ServerLevel orbit = level(Planet.EARTH_ORBIT);
            SpaceStationHandler.constructSpaceStation(pilot, orbit, Component.literal("Gateway"));
            SpaceStation station = SpaceStationHandler.getOwnedSpaceStations(pilot, orbit).iterator().next();
            stationChunk = station.position();
            orbit.setChunkForced(stationChunk.x, stationChunk.z, true);
            BlockPos deck = stationChunk.getMiddleBlockPosition(100);
            platform(orbit, deck, 6);
            orbit.setBlockAndUpdate(deck.east(4), SBBlocks.FUEL_DEPOT.defaultBlockState());
            FuelDepotBlockEntity depot = (FuelDepotBlockEntity) orbit.getBlockEntity(deck.east(4));
            depot.tank().insert(FluidResource.of(ModFluids.FUEL.get()), FluidAmounts.toPlatformAmount(12_000), false);
            depot.report();
            orbit.setBlockAndUpdate(deck.west(4), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState());
        });

        run("navigation: station listed with known depot, Moon return feasibility, tier gating", () -> {
            pilot.startRiding(rocket, true);
            NavigationData nav = NavigationService.build(pilot, rocket);
            NavigationData.Entry station = nav.entries().stream().filter(e -> e.type().equals("STATION")).findFirst().orElseThrow();
            check(station.label().equals("Gateway"), "station name");
            check(station.knownDepots() == 1 && station.knownFuel() == 12_000, "orbital depot known to navigation");
            NavigationData.Entry venus = nav.entries().stream().filter(e -> e.key().startsWith("ad_astra:venus|SURFACE")).findFirst().orElseThrow();
            check(!venus.tierOk(2), "Venus beyond a Tier 2 hull");
            note(String.format("from Earth surface (%d destinations): Gateway %,d mB, Moon %,d mB, Mars %,d mB (return %,d)",
                nav.entries().size(), station.fuelCost(),
                nav.entries().stream().filter(e -> e.key().equals("ad_astra:moon|SURFACE")).findFirst().orElseThrow().fuelCost(),
                nav.entries().stream().filter(e -> e.key().equals("ad_astra:mars|SURFACE")).findFirst().orElseThrow().fuelCost(),
                nav.entries().stream().filter(e -> e.key().equals("ad_astra:mars|SURFACE")).findFirst().orElseThrow().returnCost()));
            Component reply = NavigationService.setCourse(pilot, rocket, station.key());
            check(SpacecraftHolder.of(rocket).sbf$getFlightPlan() != null, "course accepted: " + reply.getString());
        });

        run("!launch 1: Ad Astra countdown with planned fuel burn", this::launch);

        await("journey 1: countdown, ascent, travel state, docking at Gateway", () -> flyAndCheck(() -> pilot.level().dimension().equals(Planet.EARTH_ORBIT)), 3_000, () -> {
            ItemStack item = rocketItemFromLander(pilot);
            check(item.is(ModItems.TIER_2_ROCKET.get()), "rocket item recovered from the lander");
            check(itemFuel(item) == launchFuel - expectedBurn, "fuel after docking " + itemFuel(item) + " expected " + (launchFuel - expectedBurn));
            SpacecraftLoadout flown = item.get(SBDataComponents.LOADOUT);
            check(flown != null && flown.engine() == Items.AIR && flown.get(1) == SBItems.AUXILIARY_FUEL_TANK, "loadout survived the flight");
            check(flown.conditionOf(0) == SpacecraftLoadout.FULL - 30, "stock engine wore once on launch: " + flown.conditionOf(0));
            note(String.format("Earth surface -> Gateway burned %,d mB; %,d mB left", expectedBurn, itemFuel(item)));
            ServerLevel orbit = (ServerLevel) pilot.level();
            BlockPos deck = stationChunk.getMiddleBlockPosition(100);
            pilot.teleportTo(orbit, deck.getX() + 0.5, deck.getY() + 1, deck.getZ() + 2.5, 0, 0);
            pilot.getInventory().add(item);
        });

        awaitTicking("Gateway deck entity-ticking", () -> level(Planet.EARTH_ORBIT), () -> stationChunk.getMiddleBlockPosition(100));

        run("redeploy at Gateway: name, components and fuel intact", () -> {
            ServerLevel orbit = (ServerLevel) pilot.level();
            BlockPos deck = stationChunk.getMiddleBlockPosition(100);
            ItemStack item = pilot.getInventory().items.stream().filter(st -> st.is(ModItems.TIER_2_ROCKET.get())).findFirst().orElseThrow();
            long fuel = itemFuel(item);
            rocket = deploy(pilot, orbit, deck, item.copyAndClear());
            check(rocket.getCustomName() != null && rocket.getCustomName().getString().equals("Pathfinder"), "name survived");
            check(FlightController.fuelMb(rocket) == fuel, "fuel survived redeploy");
        });

        await("orbital depot: tops the rocket up in orbit", () -> FlightController.fuelMb(rocket) >= 8_500, 400, () -> {});

        run("orbital shipyard: vacuum engine installs in zero-g", () -> {
            ServerLevel orbit = (ServerLevel) pilot.level();
            BlockPos deck = stationChunk.getMiddleBlockPosition(100);
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) orbit.getBlockEntity(deck.west(4));
            check(console.inOrbit(), "console knows it is in orbit");
            console.getEnergy(null).insert(40_000, false);
            ShipyardMenu menu = ShipyardMenu.server(2, pilot.getInventory(), console, new com.starboundfrontier.spacecraft.RocketTarget(rocket), rocket);
            check(menu.slots.get(0).mayPlace(new ItemStack(SBItems.VACUUM_ENGINE)), "vacuum engine allowed in orbit");
            menu.slots.get(0).set(new ItemStack(SBItems.VACUUM_ENGINE));
            menu.removed(pilot);
            check(SpacecraftHolder.of(rocket).sbf$getLoadout().engine() == SBItems.VACUUM_ENGINE, "engine installed");
        });

        run("navigation from the station: no ascent leg, Moon far cheaper than from the ground", () -> {
            pilot.startRiding(rocket, true);
            NavigationData nav = NavigationService.build(pilot, rocket);
            NavigationData.Entry moon = nav.entries().stream().filter(e -> e.key().equals("ad_astra:moon|SURFACE")).findFirst().orElseThrow();
            check(nav.originOrbit() && moon.ascent() == 0, "departing from orbit has no ascent");
            note(String.format("Gateway -> Moon with vacuum engine: %,d mB (dv %.1f)", moon.fuelCost(), moon.transfer() + moon.descent()));
            NavigationService.setCourse(pilot, rocket, moon.key());
        });

        run("!launch 2: from the station", this::launch);

        await("journey 2: station to the lunar surface", () -> flyAndCheck(() -> pilot.level().dimension().location().equals(MOON)), 3_000, () -> {
            ItemStack item = rocketItemFromLander(pilot);
            check(itemFuel(item) == launchFuel - expectedBurn, "fuel after landing");
            check(item.get(SBDataComponents.LOADOUT).engine() == SBItems.VACUUM_ENGINE, "vacuum engine still installed");
            note(String.format("Gateway -> Moon burned %,d mB; %,d mB left", expectedBurn, itemFuel(item)));
            pilot.getInventory().add(item);
        });

        run("emergency beacon: pilot (only) returns to Earth", () -> {
            ItemStack beacon = new ItemStack(SBItems.EMERGENCY_BEACON);
            pilot.setItemInHand(InteractionHand.MAIN_HAND, beacon);
            var result = beacon.use(pilot.level(), pilot, InteractionHand.MAIN_HAND);
            check(result.getResult().consumesAction(), "beacon starts channelling: " + result.getResult() + " passenger=" + pilot.isPassenger()
                + " vehicle=" + pilot.getVehicle() + " dim=" + pilot.level().dimension().location() + " using=" + pilot.isUsingItem());
            beacon.finishUsingItem(pilot.level(), pilot);
            check(pilot.level().dimension() == Level.OVERWORLD, "back on Earth");
            check(beacon.isEmpty(), "beacon consumed");
            check(pilot.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS), "pilot arrives exhausted");
        });

        planCrewed();

        run("persistence setup: fitted, fuelled, named rocket with course; depot and console", () -> {
            ServerLevel earth = server.overworld();
            platform(earth, PERSIST_PAD, 3);
            ItemStack item = new ItemStack(ModItems.TIER_3_ROCKET.get());
            item.set(SBDataComponents.LOADOUT, SpacecraftLoadout.EMPTY.with(0, SBItems.HEAVY_LIFT_ENGINE).with(1, SBItems.AUXILIARY_FUEL_TANK));
            Rocket r = deploy(pilot, earth, PERSIST_PAD, item);
            r.setCustomName(Component.literal("Persistence"));
            r.fluidContainer().insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), FluidAmounts.toPlatformAmount(10_500), false);
            r.inventory().setItem(5, new ItemStack(Items.DIAMOND, 7));
            pilot.startRiding(r, true);
            NavigationService.setCourse(pilot, r, Destination.surface(MOON).key());
            pilot.stopRiding();
            earth.setBlockAndUpdate(PERSIST_PAD.south(6), SBBlocks.FUEL_DEPOT.defaultBlockState());
            ((FuelDepotBlockEntity) earth.getBlockEntity(PERSIST_PAD.south(6))).tank()
                .insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), FluidAmounts.toPlatformAmount(7_777), false);
            earth.setBlockAndUpdate(PERSIST_PAD.north(6), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            ((ShipyardConsoleBlockEntity) earth.getBlockEntity(PERSIST_PAD.north(6))).getEnergy(null).insert(33_300, false);
            earth.setBlockAndUpdate(PERSIST_PAD.south(6).above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); // hold: no auto-refuel
            pilot.connection.disconnect(Component.literal("self-test done"));
            server.saveEverything(true, true, true);
        });
    }

    // ------------------------------------------------------------------ crewed spacecraft (Stage 2)

    private SpacecraftRecord crewed;
    private SpacecraftRecord freighter;
    private long crewedLaunchFuel;
    private long crewedCost;

    private SpacecraftEntity exteriorNear(ServerLevel level, BlockPos pos) {
        List<SpacecraftEntity> found = level.getEntitiesOfClass(SpacecraftEntity.class, new AABB(pos).inflate(8),
            e -> crewed != null && e.shipId().map(crewed.id()::equals).orElse(false));
        check(found.size() <= 1, "duplicate exteriors: " + found.size());
        return found.isEmpty() ? null : found.getFirst();
    }

    private void crewedLaunch(String what, java.util.function.Predicate<NavigationData.Entry> pick) {
        NavigationData nav = NavigationService.build(pilot, NavigationService.contextFor(crewed));
        NavigationData.Entry entry = nav.entries().stream().filter(pick).findFirst()
            .orElseThrow(() -> new AssertionError("destination not listed: " + what + " in "
                + nav.entries().stream().map(NavigationData.Entry::key).toList()));
        String destinationKey = entry.key();
        check(entry.compatible(), "destination compatible: " + entry.blockers());
        Component reply = NavigationService.setCourse(pilot, NavigationService.contextFor(crewed), destinationKey);
        check(crewed.plan() != null, "course accepted: " + reply.getString());
        crewedLaunchFuel = crewed.fuelMb();
        crewedCost = entry.fuelCost();
        check(crewedCost <= crewedLaunchFuel, "fuel for the leg: needs " + crewedCost + " has " + crewedLaunchFuel);
        Component result = ShipTravel.launch(pilot, crewed);
        check(crewed.transit() != null, "launched: " + result.getString());
        check(crewed.fuelMb() == crewedLaunchFuel - crewedCost, "burned exactly " + crewedCost + " mB, has " + crewed.fuelMb());
        note(String.format("crewed launch to %s: %,d mB, %d ticks, %s", destinationKey, crewedCost, entry.durationTicks(), entry.distance()));
    }

    private void planCrewed() {
        run("!crewed setup: clamp, depot and console on Earth", () -> {
            ServerLevel earth = server.overworld();
            forceLoad(earth, CREW);
            platform(earth, CREW, 9);
            var clampState = SBBlocks.DOCKING_CLAMP.defaultBlockState();
            earth.setBlockAndUpdate(CREW, clampState);
            clampState.getBlock().setPlacedBy(earth, CREW, clampState, pilot, new ItemStack(SBItems.DOCKING_CLAMP));
            EnergyApi.BLOCK.find(earth, CREW, Direction.UP).insert(60_000, false);
            FluidApi.BLOCK.find(earth, CREW, Direction.UP).insert(FluidResource.of(ModFluids.OXYGEN.get()), FluidAmounts.toPlatformAmount(16_000), false);
            earth.setBlockAndUpdate(CREW.east(5), SBBlocks.FUEL_DEPOT.defaultBlockState());
            earth.setBlockAndUpdate(CREW.west(5), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            earth.setBlockAndUpdate(CREW.east(5).above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); // depot on hold until fitted
            pilot.teleportTo(earth, CREW.getX() + 0.5, CREW.getY(), CREW.getZ() + 6.5, 180, 0);
        });
        awaitTicking("crewed site entity-ticking", () -> server.overworld(), () -> CREW);

        run("!shuttle placed on the clamp: record, single exterior, item consumed", () -> {
            ServerLevel earth = server.overworld();
            ItemStack item = new ItemStack(SBItems.EXPLORATION_SHUTTLE);
            item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Odyssey"));
            pilot.setItemInHand(InteractionHand.MAIN_HAND, item);
            item.useOn(new UseOnContext(pilot, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(CREW), Direction.UP, CREW, false)));
            check(item.isEmpty(), "hull item consumed (state lives in the record, never in two places)");
            List<SpacecraftRecord> mine = List.copyOf(SpacecraftRegistry.get(server).ownedBy(pilot.getUUID()));
            check(mine.size() == 1, "one record for the pilot, found " + mine.size());
            crewed = mine.getFirst();
            check(crewed.name().equals("Odyssey") && crewed.hull() == HullType.SHUTTLE, "identity");
            check(crewed.interiorIndex() >= 0, "interior plot assigned");
            check(exteriorNear(earth, CREW) != null, "exterior spawned");
            check(!DockingClampBlock.isFree(earth, CREW), "clamp occupied by the shuttle");
            check(CREW.equals(crewed.location().clamp()), "record remembers the clamp: " + crewed.location());
            check(!SpacecraftStats.compute(HullType.SHUTTLE, crewed.loadout(), 0).hasEngine(), "unfitted hull has no engine");
            check(!NavigationService.build(pilot, NavigationService.contextFor(crewed)).entries().stream()
                .anyMatch(NavigationData.Entry::compatible), "unfitted hull cannot go anywhere");
        });

        run("!crewed shipyard: typed bays at the console, compatibility enforced", () -> {
            ServerLevel earth = server.overworld();
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) earth.getBlockEntity(CREW.west(5));
            console.getEnergy(null).insert(60_000, false);
            ShipyardConsoleBlockEntity.Serviced serviced = console.findTarget();
            check(serviced != null && serviced.target() == crewed, "console finds the parked shuttle");
            ShipyardMenu menu = ShipyardMenu.server(3, pilot.getInventory(), console, crewed, serviced.key());
            check(!menu.slots.get(1).mayPlace(new ItemStack(SBItems.CARGO_MODULE)), "cargo module refused in a tank bay");
            check(!menu.slots.get(0).mayPlace(new ItemStack(SBItems.VACUUM_ENGINE)), "vacuum engine needs orbit");
            menu.slots.get(0).set(new ItemStack(SBItems.CRYOGENIC_ENGINE));
            menu.slots.get(1).set(new ItemStack(SBItems.AUXILIARY_FUEL_TANK));
            menu.slots.get(3).set(new ItemStack(SBItems.CARGO_MODULE));
            menu.slots.get(4).set(new ItemStack(SBItems.BATTERY_BANK));
            menu.slots.get(5).set(new ItemStack(SBItems.LIFE_SUPPORT_MODULE));
            menu.slots.get(8).set(new ItemStack(SBItems.LANDING_GEAR));
            menu.removed(pilot);
            SpacecraftLoadout expected = SpacecraftLoadout.EMPTY.with(0, SBItems.CRYOGENIC_ENGINE).with(1, SBItems.AUXILIARY_FUEL_TANK)
                .with(3, SBItems.CARGO_MODULE).with(4, SBItems.BATTERY_BANK).with(5, SBItems.LIFE_SUPPORT_MODULE).with(8, SBItems.LANDING_GEAR);
            check(crewed.loadout().equals(expected), "loadout committed: " + crewed.loadout());
            check(console.energy().getStoredAmount() == 60_000 - 6 * ShipyardRules.GROUND_OPERATION_ENERGY, "console charged per operation: "
                + console.energy().getStoredAmount());
            SpacecraftStats s = crewed.stats();
            note(String.format("Odyssey fitted: %.1f t dry, tank %,d mB, %d cargo slots, battery %,d E, O2 %,d mB",
                s.dryMass(), s.fuelCapacity(), s.cargoSlots(), s.batteryCapacity(), s.oxygenCapacity()));
        });

        run("depot: loaded with Cryo Fuel for the cryogenic engine", () -> {
            ServerLevel earth = server.overworld();
            FuelDepotBlockEntity depot = (FuelDepotBlockEntity) earth.getBlockEntity(CREW.east(5));
            depot.tank().insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), FluidAmounts.toPlatformAmount(20_000), false);
            earth.setBlockAndUpdate(CREW.east(5).above(), Blocks.AIR.defaultBlockState());
        });

        await("depot refuels the parked shuttle; clamp charges power and oxygen",
            () -> crewed.fuelMb() >= crewed.fuelCapacity() && crewed.energy() >= 5_000 && crewed.oxygenMb() >= 1_000, 1_200, () -> {
                FuelDepotBlockEntity depot = (FuelDepotBlockEntity) server.overworld().getBlockEntity(CREW.east(5));
                check(depot.fuelMb() == 20_000 - crewed.fuelMb(), "no fuel created: depot " + depot.fuelMb() + " ship " + crewed.fuelMb());
                check(crewed.fuel().isOf(ModFluids.CRYO_FUEL.get()), "cryo fuel aboard");
                note(String.format("refuelled: %,d mB; power %,d E; O2 %,d mB", crewed.fuelMb(), crewed.energy(), crewed.oxygenMb()));
            });

        run("!board: walkable interior with cockpit, life support breathable", () -> {
            Interiors.board(pilot, crewed);
            check(pilot.level().dimension().equals(Interiors.DIMENSION), "pilot inside the interior dimension");
            check(crewed.interiorBuilt(), "interior built on first boarding");
            check(crewed.equals(Interiors.recordAt(server, pilot.blockPosition())), "interior plot maps back to the record");
            ServerLevel interior = (ServerLevel) pilot.level();
            BlockPos origin = Interiors.origin(crewed.interiorIndex());
            int consoles = 0, beds = 0, terminals = 0, lifeSupport = 0, airlock = 0;
            for (BlockPos p : BlockPos.betweenClosed(origin, origin.offset(12, 8, 20))) {
                var b = interior.getBlockState(p).getBlock();
                if (b == SBBlocks.NAVIGATION_CONSOLE) consoles++;
                if (b instanceof net.minecraft.world.level.block.BedBlock) beds++;
                if (b == SBBlocks.SHIP_TERMINAL) terminals++;
                if (b == SBBlocks.LIFE_SUPPORT_UNIT) lifeSupport++;
                if (b == SBBlocks.AIRLOCK_HATCH) airlock++;
            }
            check(consoles >= 1 && beds >= 1 && terminals >= 1 && lifeSupport >= 1 && airlock >= 1,
                "fixtures: nav " + consoles + " bed " + beds + " terminal " + terminals + " ls " + lifeSupport + " airlock " + airlock);
            check(Interiors.lifeSupportOnline(crewed), "life support online");
            check(OxygenApi.API.hasOxygen(pilot), "cabin breathable through Ad Astra's oxygen system");
            check(!pilot.level().getBlockState(pilot.blockPosition().below()).isAir(), "standing on the deck");
        });

        run("!crewed launch 1: cockpit course to the lunar surface (landing gear)", () -> {
            String key = Destination.surface(MOON).key();
            crewedLaunch("Moon surface", e -> e.key().equals(key));
        });

        run("travel state: exterior departs, clamp freed, airlock sealed", () -> {
            check(DockingClampBlock.isFree(server.overworld(), CREW), "clamp released at launch");
            BlockPos before = pilot.blockPosition();
            Interiors.exit(pilot, crewed);
            check(pilot.level().dimension().equals(Interiors.DIMENSION) && pilot.blockPosition().equals(before), "cannot leave in transit");
        });

        await("transit 1: walk around inside until the shuttle lands on the Moon", () -> crewed.transit() == null, 1_600, () -> {
            check(crewed.location().dimension().location().equals(MOON), "landed on the Moon: " + crewed.location());
            check(crewed.location().parked(), "parked after landing");
            check(pilot.level().dimension().equals(Interiors.DIMENSION), "crew stayed aboard throughout");
            check(crewed.loadout().conditionOf(0) < 1000, "engine wore on launch");
            note("landed at " + crewed.location().pos().toShortString() + " with " + crewed.fuelMb() + " mB");
        });

        run("exit onto the Moon next to the hull", () -> {
            Interiors.exit(pilot, crewed);
            check(pilot.level().dimension().location().equals(MOON), "pilot outside on the Moon");
            check(pilot.position().distanceTo(Vec3.atBottomCenterOf(crewed.location().pos())) < 8, "next to the ship");
            ServerLevel moon = (ServerLevel) pilot.level();
            forceLoad(moon, crewed.location().pos());
        });

        awaitTicking("lunar landing site entity-ticking", () -> level(ResourceKey.create(Registries.DIMENSION, MOON)), () -> crewed.location().pos());

        await("lunar exterior present (single)", () -> exteriorNear((ServerLevel) pilot.level(), crewed.location().pos()) != null, 100, () -> {});

        run("cargo: items in the hold have mass; hatch panel tops up fuel from a canister", () -> {
            crewed.cargo().setItem(0, new ItemStack(Items.IRON_INGOT, 64));
            crewed.cargo().setItem(1, new ItemStack(ModItems.DESH_INGOT.get(), 32));
            check(Math.abs(crewed.cargo().mass() - 0.6) < 1e-6, "cargo mass 0.6 t, is " + crewed.cargo().mass());
            ItemStack canister = new ItemStack(SBItems.FUEL_CANISTER);
            var tank = new ModifyOnlyContext(canister).find(FluidApi.ITEM);
            tank.insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), FluidAmounts.toPlatformAmount(4_000), false);
            check(itemFuel(canister) == 4_000, "canister full: " + itemFuel(canister));
            ShipMenus.openHatch(pilot, crewed);
            check(pilot.containerMenu instanceof ShipPanelMenu, "hatch panel opens beside the hull: " + pilot.containerMenu);
            ShipPanelMenu panel = (ShipPanelMenu) pilot.containerMenu;
            long before = crewed.fuelMb();
            long space = crewed.fuelCapacity() - before;
            panel.slots.get(0).set(canister);
            panel.broadcastChanges();
            check(crewed.fuelMb() == before + Math.min(space, 4_000), "canister emptied into the tank: " + before + " -> " + crewed.fuelMb());
            pilot.closeContainer();
        });

        run("maintenance: spare parts kit repairs the most worn component", () -> {
            crewed.setLoadout(crewed.loadout().withCondition(8, 400));
            pilot.getInventory().add(new ItemStack(SBItems.SPARE_PARTS_KIT, 1));
            check(ShipPanelMenu.minorRepair(pilot, crewed), "repair applied");
            check(crewed.loadout().conditionOf(8) == 400 + ShipyardRules.KIT_REPAIR, "landing gear +25 %: " + crewed.loadout().conditionOf(8));
            check(pilot.getInventory().countItem(SBItems.SPARE_PARTS_KIT) == 0, "kit consumed");
        });

        run("recovery: a lost exterior is re-created from the record, never duplicated", () -> {
            ServerLevel moon = (ServerLevel) pilot.level();
            SpacecraftEntity ext = exteriorNear(moon, crewed.location().pos());
            ext.discard();
            ShipExterior.ensure(moon, crewed);
            ShipExterior.ensure(moon, crewed);
            check(exteriorNear(moon, crewed.location().pos()) != null, "exterior restored once");
        });

        run("!crewed launch 2: back to the Earth Docking Clamp", () -> {
            Interiors.board(pilot, crewed);
            crewedLaunch("Earth clamp", e -> e.type().equals("DOCK") && e.key().endsWith(CREW.getX() + "," + CREW.getY() + "," + CREW.getZ()));
        });

        await("transit 2: docks on the Earth clamp", () -> crewed.transit() == null, 1_600, () -> {
            check(crewed.location().dimension().equals(Level.OVERWORLD), "back on Earth: " + crewed.location());
            check(CREW.equals(crewed.location().clamp()), "docked on the clamp");
            check(!DockingClampBlock.isFree(server.overworld(), CREW), "clamp occupied again");
            note("docked with " + crewed.fuelMb() + " mB left");
        });

        await("Earth exterior back on the clamp (single)", () -> exteriorNear(server.overworld(), CREW) != null, 200, () -> {
            Interiors.exit(pilot, crewed);
            check(pilot.level().dimension().equals(Level.OVERWORLD), "pilot stepped out on Earth");
            check(crewed.cargo().getItem(1).is(ModItems.DESH_INGOT.get()), "cargo carried home");
            check(SpacecraftRegistry.get(server).ownedBy(pilot.getUUID()).size() == 1, "still exactly one record");
            server.overworld().setBlockAndUpdate(CREW.east(5).above(), Blocks.REDSTONE_BLOCK.defaultBlockState()); // freeze fuel for phase 2
            try {
                Files.writeString(CREWED_FILE, crewed.id() + "\n" + crewed.fuelMb() + "\n" + crewed.loadout().toTag());
            } catch (IOException e) {
                throw new AssertionError(e);
            }
        });

        // ---- Industrial Freighter: placed on open ground, heavy-lift fitted, fuelled with standard fuel, flown to the Moon.
        run("!freighter setup: open-ground site, depot and console", () -> {
            ServerLevel earth = server.overworld();
            forceLoad(earth, FREIGHT);
            platform(earth, FREIGHT, 8);
            earth.setBlockAndUpdate(FREIGHT.east(6), SBBlocks.FUEL_DEPOT.defaultBlockState());
            earth.setBlockAndUpdate(FREIGHT.west(5), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            pilot.teleportTo(earth, FREIGHT.getX() + 0.5, FREIGHT.getY(), FREIGHT.getZ() + 6.5, 180, 0);
        });
        awaitTicking("freighter site entity-ticking", () -> server.overworld(), () -> FREIGHT);

        run("!freighter placed on the ground: delivered charged, distinct hull", () -> {
            ServerLevel earth = server.overworld();
            ItemStack item = new ItemStack(SBItems.INDUSTRIAL_FREIGHTER);
            item.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal("Mule"));
            pilot.setItemInHand(InteractionHand.MAIN_HAND, item);
            BlockPos ground = FREIGHT.below();
            item.useOn(new UseOnContext(pilot, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
            check(item.isEmpty(), "freighter item consumed");
            freighter = SpacecraftRegistry.get(server).ownedBy(pilot.getUUID()).stream().filter(r -> r.name().equals("Mule")).findFirst()
                .orElseThrow(() -> new AssertionError("freighter record missing"));
            check(freighter.hull() == HullType.FREIGHTER && freighter.interiorIndex() != crewed.interiorIndex(), "own hull and interior plot");
            check(freighter.energy() == HullType.FREIGHTER.baseBattery(), "delivered with a charged battery: " + freighter.energy());
            check(freighter.location().clamp() == null, "landed, not docked");
        });

        run("!freighter shipyard: heavy-lift engine required to lift a loaded freighter off Earth", () -> {
            ServerLevel earth = server.overworld();
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) earth.getBlockEntity(FREIGHT.west(5));
            console.getEnergy(null).insert(60_000, false);
            ShipyardConsoleBlockEntity.Serviced serviced = console.findTarget();
            check(serviced != null && serviced.target() == freighter, "console finds the freighter");
            ShipyardMenu menu = ShipyardMenu.server(4, pilot.getInventory(), console, freighter, serviced.key());
            menu.slots.get(0).set(new ItemStack(SBItems.HEAVY_LIFT_ENGINE));
            menu.slots.get(3).set(new ItemStack(SBItems.CARGO_MODULE));
            menu.slots.get(7).set(new ItemStack(SBItems.LIFE_SUPPORT_MODULE));
            menu.slots.get(8).set(new ItemStack(SBItems.LANDING_GEAR));
            menu.removed(pilot);
            check(freighter.loadout().engine() == SBItems.HEAVY_LIFT_ENGINE && freighter.loadout().get(8) == SBItems.LANDING_GEAR, "fitted");
            SpacecraftStats s = freighter.stats();
            check(s.cargoSlots() == 30, "freighter hold: " + s.cargoSlots());
            // With all three cargo bays filled and the hold loaded, only the heavy-lift engine gets it off the ground.
            SpacecraftLoadout full = freighter.loadout().with(4, SBItems.CARGO_MODULE).with(5, SBItems.CARGO_MODULE);
            double heavyCargo = 45 * SpacecraftStats.TONNES_PER_STACK;
            SpacecraftStats cryoLoaded = SpacecraftStats.compute(HullType.FREIGHTER, full.with(0, SBItems.CRYOGENIC_ENGINE), heavyCargo);
            SpacecraftStats heavyLoaded = SpacecraftStats.compute(HullType.FREIGHTER, full, heavyCargo);
            check(cryoLoaded.totalMass() > cryoLoaded.liftAt(9.807), "cryogenic engine cannot lift a loaded freighter off Earth");
            check(heavyLoaded.totalMass() <= heavyLoaded.liftAt(9.807), "heavy-lift engine can");
            freighter.cargo().setItem(0, new ItemStack(Items.IRON_BLOCK, 64));
            freighter.setOxygen(4_000);
            note(String.format("Mule fitted: %.1f t dry + %.1f t cargo, tank %,d mB, %d slots", s.dryMass(), freighter.cargo().mass(),
                s.fuelCapacity(), s.cargoSlots()));
            FuelDepotBlockEntity depot = (FuelDepotBlockEntity) earth.getBlockEntity(FREIGHT.east(6));
            depot.tank().insert(FluidResource.of(ModFluids.FUEL.get()), FluidAmounts.toPlatformAmount(20_000), false);
        });

        await("freighter refuelled with standard fuel by the depot", () -> freighter.fuelMb() >= freighter.fuelCapacity(), 1_200, () ->
            check(freighter.fuel().isOf(ModFluids.FUEL.get()), "standard fuel"));

        run("!freighter launch: board and fly to the Moon (landing gear)", () -> {
            Interiors.board(pilot, freighter);
            check(freighter.equals(Interiors.recordAt(server, pilot.blockPosition())), "aboard the freighter's own interior");
            SpacecraftRecord shuttle = crewed;
            crewed = freighter;
            try {
                String key = Destination.surface(MOON).key();
                crewedLaunch("Moon surface (freighter)", e -> e.key().equals(key));
            } finally {
                crewed = shuttle;
            }
        });

        await("freighter transit: lands on the Moon", () -> freighter.transit() == null, 1_600, () -> {
            check(freighter.location().dimension().location().equals(MOON) && freighter.location().parked(), "landed: " + freighter.location());
            check(freighter.cargo().getItem(0).is(Items.IRON_BLOCK), "cargo aboard");
            note("Mule landed on the Moon with " + freighter.fuelMb() + " mB");
            Interiors.exit(pilot, freighter);
            check(pilot.level().dimension().location().equals(MOON), "pilot stepped out on the Moon");
            pilot.teleportTo(server.overworld(), CREW.getX() + 0.5, CREW.getY(), CREW.getZ() + 6.5, 0, 0);
        });
    }

    // ------------------------------------------------------------------ phase 2 (after restart)

    private void planPhase2() {
        run("restart: force-load the test area (no players online)", () -> {
            ChunkPos c = new ChunkPos(PERSIST_PAD);
            server.overworld().setChunkForced(c.x, c.z, true);
        });
        await("restart: spacecraft reloaded from disk with loadout, fuel, course, cargo and name",
            () -> !server.overworld().getEntitiesOfClass(Rocket.class, new AABB(PERSIST_PAD).inflate(3)).isEmpty(), 200, () -> {
                Rocket r = server.overworld().getEntitiesOfClass(Rocket.class, new AABB(PERSIST_PAD).inflate(3)).getFirst();
                SpacecraftHolder h = SpacecraftHolder.of(r);
                check(h.sbf$getLoadout().equals(SpacecraftLoadout.EMPTY.with(0, SBItems.HEAVY_LIFT_ENGINE).with(1, SBItems.AUXILIARY_FUEL_TANK)), "loadout");
                check(FlightController.fuelMb(r) == 10_500, "fuel " + FlightController.fuelMb(r));
                check(FlightController.fuelResource(r).isOf(ModFluids.CRYO_FUEL.get()), "fuel type");
                check(h.sbf$getFuelCapacity() == 10_500, "capacity");
                check(h.sbf$getFlightPlan() != null && h.sbf$getFlightPlan().destination().equals(Destination.surface(MOON)), "course");
                check(r.inventory().getItem(5).is(Items.DIAMOND) && r.inventory().getItem(5).getCount() == 7, "cargo");
                check("Persistence".equals(r.getCustomName().getString()), "name");
                check(server.overworld().getEntitiesOfClass(Rocket.class, new AABB(PERSIST_PAD).inflate(3)).size() == 1, "no duplicate rockets");
            });
        run("restart: depot contents, console energy and known-supply registry restored", () -> {
            ServerLevel earth = server.overworld();
            FuelDepotBlockEntity depot = (FuelDepotBlockEntity) earth.getBlockEntity(PERSIST_PAD.south(6));
            check(depot != null && depot.fuelMb() == 7_777, "depot fuel " + (depot == null ? "missing" : depot.fuelMb()));
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) earth.getBlockEntity(PERSIST_PAD.north(6));
            check(console != null && console.energy().getStoredAmount() == 33_300, "console energy");
            depot.report();
            check(FuelDepotRegistry.get(server).supplyIn(Level.OVERWORLD).fuelMb() >= 7_777, "registry");
            check(FuelDepotRegistry.get(server).supplyIn(Planet.EARTH_ORBIT).depots() == 1, "orbital depot still known while unloaded");
        });
        run("restart: crewed spacecraft record restored (identity, components, fuel, cargo, dock)", () -> {
            List<String> saved;
            try {
                saved = Files.readAllLines(CREWED_FILE);
            } catch (IOException e) {
                throw new AssertionError("phase 1 crewed marker missing", e);
            }
            SpacecraftRecord r = SpacecraftRegistry.get(server).get(UUID.fromString(saved.get(0)));
            check(r != null, "record reloaded");
            crewed = r;
            check(r.name().equals("Odyssey") && r.hull() == HullType.SHUTTLE, "identity");
            check(r.fuelMb() == Long.parseLong(saved.get(1)), "fuel " + r.fuelMb() + " vs " + saved.get(1));
            check(r.loadout().toTag().toString().equals(saved.get(2)), "loadout + condition");
            check(r.cargo().getItem(1).is(ModItems.DESH_INGOT.get()) && r.cargo().getItem(1).getCount() == 32, "cargo");
            check(CREW.equals(r.location().clamp()) && r.serviceable(), "docked at the clamp");
            var dock = com.starboundfrontier.dock.DockRegistry.get(server).get(net.minecraft.core.GlobalPos.of(Level.OVERWORLD, CREW));
            check(dock != null && r.id().equals(dock.occupant()), "dock registry occupant");
            forceLoad(server.overworld(), CREW);
        });
        await("restart: exactly one crewed exterior on the clamp", () -> exteriorNear(server.overworld(), CREW) != null, 200, () -> {});
    }
}
