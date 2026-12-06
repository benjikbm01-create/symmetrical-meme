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

    // ------------------------------------------------------------------ 5B: journeys, flight, crews, pads

    @GameTest(template = EMPTY_STRUCTURE)
    public void journeyTimesFollowTheDistanceModel(GameTestHelper h) {
        var P = com.starhaven.world.Planets.class;
        int moon = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.EARTH, com.starhaven.world.Planets.MOON);
        int mars = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.EARTH_ORBIT, com.starhaven.world.Planets.MARS);
        int jupiter = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.EARTH_ORBIT, com.starhaven.world.Planets.JUPITER_ORBIT);
        int up = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.EARTH, com.starhaven.world.Planets.EARTH_ORBIT);
        int europa = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.JUPITER_ORBIT, com.starhaven.world.Planets.EUROPA);
        check(up == 400, "surface to orbit 20 s: " + up);
        check(moon == 1200, "Earth to Moon 1 min: " + moon);
        check(Math.abs(mars - 3600) < 120, "Earth to Mars about 3 min: " + mars);
        check(jupiter > 9000 && jupiter < 10200, "Earth to Jupiter about 8 min: " + jupiter);
        check(europa == 900, "giant to moon 45 s: " + europa);
        ItemStack ion = new ItemStack(ModItems.UPGRADE_ION_DRIVE);
        var stats = new com.starhaven.space.ShipStats(com.starhaven.space.ShipClass.KESTREL, java.util.Set.of(com.starhaven.space.Upgrade.ION_DRIVE));
        int fast = com.starhaven.space.Travel.ticks(com.starhaven.world.Planets.EARTH_ORBIT, com.starhaven.world.Planets.MARS, stats);
        check(Math.abs(fast - Math.round(mars * 0.55)) <= 1, "the Ion Drive cuts 45 %: " + fast + " vs " + mars);
        check(ion.getItem() == com.starhaven.space.Upgrade.ION_DRIVE.item(), "upgrade item wired");
        h.succeed();
    }

    /**
     * Stage 7K replaced Stage 5's manual local flight with ground maneuvering: G lifts the ship into a low hover, the
     * server moves it (burning a little fuel), G sets it down again and the pilot stays aboard throughout.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void localFlightBurnsFuelAndLands(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) h.setBlock(new BlockPos(x, 0, z), net.minecraft.world.level.block.Blocks.STONE);
        BlockPos floor = h.absolutePos(new BlockPos(2, 1, 2));
        var ship = com.starhaven.registry.ModEntities.SKYLARK.create(level);
        ship.moveTo(floor.getX() + 0.5, floor.getY(), floor.getZ() + 0.5, 0, 0);
        ship.setFuel(500);
        level.addFreshEntity(ship);
        var pilot = h.makeMockServerPlayerInLevel();
        pilot.moveTo(ship.getX(), ship.getY(), ship.getZ());
        check(pilot.startRiding(ship, true), "seated");
        h.runAfterDelay(5, () -> {
            ship.command(pilot, "maneuver");
            check(ship.state() == com.starhaven.ship.SkylarkEntity.State.MANEUVER, "maneuvering: " + ship.state());
            check(ship.getControllingPassenger() == null, "the server moves the ship, never the client");
        });
        h.runAfterDelay(205, () -> {
            int burned = 500 - ship.fuel();
            check(burned >= 2 && burned <= 8, "10 s of hovering burns a few fuel units: " + burned);
            check(ship.getY() - floor.getY() <= com.starhaven.ship.Maneuvering.MAX_HOVER + 1e-6, "a low hover");
            ship.command(pilot, "maneuver");
            check(ship.state() == com.starhaven.ship.SkylarkEntity.State.DESCENDING, "setting down: " + ship.state());
        });
        h.runAfterDelay(300, () -> {
            check(ship.state() == com.starhaven.ship.SkylarkEntity.State.LANDED, "landed again: " + ship.state());
            check(pilot.getVehicle() == ship, "the pilot stayed aboard");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void crewSharesResearch(GameTestHelper h) {
        var a = h.makeMockServerPlayerInLevel();
        var b = h.makeMockServerPlayerInLevel();
        var crews = com.starhaven.crew.Crews.get(h.getLevel().getServer());
        crews.leave(a);
        crews.leave(b);
        com.starhaven.discovery.Discoveries.unlock(a, "research_lunar_geology");
        check(!com.starhaven.discovery.Discoveries.knows(b, "research_lunar_geology"), "b does not know it yet");
        crews.create(a, "Test Crew");
        var crew = crews.crewOf(a.getUUID());
        check(crew != null, "crew founded");
        crews.invite(a, b);
        check(crews.invitesFor(b.getUUID()).contains(crew), "invited");
        crews.accept(b, crew.id);
        check(crews.sameCrew(a.getUUID(), b.getUUID()), "same crew");
        check(com.starhaven.discovery.Discoveries.knows(b, "research_lunar_geology"), "research pooled on joining");
        com.starhaven.discovery.Discoveries.unlock(b, "research_rover_systems");
        com.starhaven.crew.Crews.researchCompleted(b, "research_rover_systems");
        check(com.starhaven.discovery.Discoveries.knows(a, "research_rover_systems"), "a finished study reaches the crew");
        crews.leave(a);
        crews.leave(b);
        check(com.starhaven.discovery.Discoveries.knows(a, "research_rover_systems"), "leaving keeps what you learned");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void privatePadsStayPrivate(GameTestHelper h) {
        var owner = h.makeMockServerPlayerInLevel();
        var other = h.makeMockServerPlayerInLevel();
        var crews = com.starhaven.crew.Crews.get(h.getLevel().getServer());
        crews.leave(owner);
        crews.leave(other);
        var d = new com.starhaven.space.Dock(9999, "Home Base", h.getLevel().dimension(), h.absolutePos(BlockPos.ZERO), Direction.NORTH, -1);
        check(d.allows(other), "an ownerless (old) pad is public");
        d.owner = owner.getUUID();
        d.access = com.starhaven.space.Dock.Access.PRIVATE;
        check(d.allows(owner) && !d.allows(other), "private: owner only");
        d.access = com.starhaven.space.Dock.Access.CREW;
        check(!d.allows(other), "crew: not for strangers");
        crews.create(owner, "Pad Crew");
        crews.invite(owner, other);
        crews.accept(other, crews.crewOf(owner.getUUID()).id);
        check(d.allows(other), "crew: yes for the crew");
        crews.leave(owner);
        crews.leave(other);
        h.succeed();
    }

    /** Orbital survey: sites are found nearest-first, positions snap to the accuracy grid, nothing below Earth orbit. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void surveyFindsTheNearestSitesApproximately(GameTestHelper h) {
        long seed = 12345L;
        var sites = com.starhaven.industry.SurveyScanner.sitesNear(seed, com.starhaven.world.Planets.MARS, 0, 0, 6);
        check(sites.size() == 6, "six Mars sites around the origin: " + sites.size());
        double first = Math.hypot(sites.get(0)[0], sites.get(0)[1]), last = Math.hypot(sites.get(5)[0], sites.get(5)[1]);
        check(first <= last + com.starhaven.mars.MarsSites.CELL * 1.5, "nearest first: " + first + " vs " + last);
        String id = com.starhaven.industry.SurveyScanner.findId(com.starhaven.world.Planets.EUROPA, 100, -77);
        check(id.equals("survey_europa_120_-72"), "snapped to the 48-block grid: " + id);
        check(com.starhaven.industry.SurveyScanner.sitesNear(seed, com.starhaven.world.Planets.EUROPA, 0, 0, 3).size() == 3, "Europa sites");
        check(com.starhaven.industry.SurveyScanner.target(h.getLevel()) == null, "not in orbit: nothing to scan");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void venusPressureDependsOnAltitude(GameTestHelper h) {
        var p = h.makeMockServerPlayerInLevel();
        p.setPos(p.getX(), 120, p.getZ());
        check(com.starhaven.survival.Hazards.venusPressure(p, false) == 0, "high tessera: safe without the layer");
        p.setPos(p.getX(), 70, p.getZ());
        check(com.starhaven.survival.Hazards.venusPressure(p, false) == 1, "plains: needs the layer");
        check(com.starhaven.survival.Hazards.venusPressure(p, true) == 0, "plains with the layer: safe");
        p.setPos(p.getX(), 40, p.getZ());
        check(com.starhaven.survival.Hazards.venusPressure(p, true) == 2, "deep rift: even the layer strains");
        h.succeed();
    }

    /** Steering feel: nothing inside the deadzone, a gentle turn just outside it, the full rate far off the nose. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void vehicleSteeringHasADeadzoneAndAGradient(GameTestHelper h) {
        float d = com.starhaven.vehicle.SubmersibleEntity.STEER_DEADZONE, f = com.starhaven.vehicle.SubmersibleEntity.STEER_FULL;
        check(com.starhaven.vehicle.VehicleEntity.steerToward(0f, d - 1, d, f, 4.5f) == 0f, "inside the deadzone: no turn");
        float near = com.starhaven.vehicle.VehicleEntity.steerToward(0f, d + 5, d, f, 4.5f);
        float far = com.starhaven.vehicle.VehicleEntity.steerToward(0f, 120f, d, f, 4.5f);
        check(near > 0 && near < 1f, "just outside: a gentle turn " + near);
        check(Math.abs(far - 4.5f) < 1e-3, "far off the nose: full rate " + far);
        check(com.starhaven.vehicle.VehicleEntity.steerToward(0f, -120f, d, f, 4.5f) < 0, "turns the other way too");
        check(com.starhaven.vehicle.VehicleEntity.pitchWithDeadzone(5f, 8f, 70f) == 0f, "near level: no climb");
        check(Math.abs(com.starhaven.vehicle.VehicleEntity.pitchWithDeadzone(70f, 8f, 70f) - 70f) < 1e-3, "full dive still reachable");
        h.succeed();
    }

    /** Buoyancy: a powered sub holds its depth when nobody drives; one with a dead battery floats up. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void submersibleHoldsDepthAndFloatsUpWhenDead(GameTestHelper h) {
        for (int x = 0; x < 5; x++) for (int z = 0; z < 5; z++) for (int y = 1; y < 12; y++) {
            h.setBlock(x, y, z, net.minecraft.world.level.block.Blocks.WATER);
        }
        var powered = com.starhaven.registry.ModEntities.SUBMERSIBLE.create(h.getLevel());
        var dead = com.starhaven.registry.ModEntities.SUBMERSIBLE.create(h.getLevel());
        net.minecraft.world.phys.Vec3 a = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 4, 1.5));
        net.minecraft.world.phys.Vec3 b = h.absoluteVec(new net.minecraft.world.phys.Vec3(3.5, 4, 3.5));
        powered.moveTo(a.x, a.y, a.z, 0, 0);
        dead.moveTo(b.x, b.y, b.z, 0, 0);
        powered.setEnergy(powered.capacity());
        dead.setEnergy(0);
        h.getLevel().addFreshEntity(powered);
        h.getLevel().addFreshEntity(dead);
        h.runAfterDelay(120, () -> {
            check(Math.abs(powered.getY() - a.y) < 0.15, "powered sub held its depth: " + (powered.getY() - a.y));
            check(dead.getY() > b.y + 1.5, "dead sub floated up: " + (dead.getY() - b.y));
            powered.discard();
            dead.discard();
            h.succeed();
        });
    }

    /** The Condor dropship: six seats, its own stats and air, a blueprint behind Vehicle Logistics. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void condorCarriesACrewOfSix(GameTestHelper h) {
        var condor = com.starhaven.registry.ModEntities.CONDOR.create(h.getLevel());
        check(condor != null && condor.shipClass() == com.starhaven.space.ShipClass.CONDOR, "Condor entity");
        check(condor.seats() == 6, "pilot + five passengers: " + condor.seats());
        var stats = com.starhaven.space.ShipStats.of(com.starhaven.space.ShipClass.CONDOR, new net.minecraft.world.SimpleContainer(3));
        check(stats.fuelCapacity() == 3200 && stats.oxygenCapacity() >= 6 * 60 * 30, "fuel and air for six: " + stats.oxygenCapacity());
        check(com.starhaven.space.Shipyard.BLUEPRINTS.stream().anyMatch(b -> b.ship() == com.starhaven.space.ShipClass.CONDOR
            && b.research().equals("research_vehicle_logistics")), "blueprint");
        check(com.starhaven.space.Upgrade.ION_DRIVE.fits(com.starhaven.space.ShipClass.CONDOR), "takes shuttle upgrades");
        // passenger seats are distinct places inside the cabin
        java.util.Set<String> seats = new java.util.HashSet<>();
        for (double[] seat : com.starhaven.ship.CockpitSeats.CONDOR_SEATS) seats.add(seat[1] + "/" + seat[2]);
        check(seats.size() == 5, "five distinct passenger seats");
        h.succeed();
    }

    /**
     * 0.5.1: every passenger sits in a seat generated with the model (the Kestrel's used to be computed 1.1 blocks
     * behind the pilot, inside the hull), in the cabin, facing the nose; the Kestrel still fits its 4 x 7 pad.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void passengersSitInTheirGeneratedSeats(GameTestHelper h) {
        check(com.starhaven.space.ShipClass.KESTREL.width == 4 && com.starhaven.space.ShipClass.KESTREL.length == 7,
            "Kestrel pad footprint unchanged");
        Object[][] ships = {{com.starhaven.registry.ModEntities.KESTREL, com.starhaven.ship.CockpitSeats.KESTREL_SEATS},
            {com.starhaven.registry.ModEntities.CONDOR, com.starhaven.ship.CockpitSeats.CONDOR_SEATS}};
        for (Object[] row : ships) {
            @SuppressWarnings("unchecked") var type = (net.minecraft.world.entity.EntityType<com.starhaven.ship.SkylarkEntity>) row[0];
            double[][] table = (double[][]) row[1];
            com.starhaven.ship.SkylarkEntity ship = type.create(h.getLevel());
            var at = h.absoluteVec(new net.minecraft.world.phys.Vec3(1.5, 2, 1.5));
            ship.moveTo(at.x, at.y, at.z, 90, 0);   // nose to the west: forward is -x, the pilot's right is -z
            h.getLevel().addFreshEntity(ship);
            check(ship.seats() == 1 + table.length, ship.shipClass() + " seats " + ship.seats());
            java.util.List<net.minecraft.world.entity.player.Player> crew = new java.util.ArrayList<>();
            for (int i = 0; i < ship.seats(); i++) {
                var p = h.makeMockPlayer(GameType.SURVIVAL);
                check(p.startRiding(ship, true), ship.shipClass() + " seat " + i + " boards");
                crew.add(p);
            }
            for (int i = 1; i < crew.size(); i++) {
                var rel = ship.getPassengerRidingPosition(crew.get(i)).subtract(ship.position());
                double[] seat = table[i - 1];
                // forward = -x, starboard (the pilot's right, + in the table) = -z when the nose points west
                double fwd = seat[1] - ship.shipClass().drawnOffset();      // Stage 7J: the hull is drawn centred
                check(Math.abs(-rel.x - fwd) < 1e-4 && Math.abs(-rel.z - seat[2]) < 1e-4 && Math.abs(rel.y - seat[0]) < 1e-4,
                    ship.shipClass() + " passenger " + i + " at its generated seat: " + rel);
                crew.get(i).setYBodyRot(0);
                crew.get(i).setYHeadRot(0);
                ship.onPassengerTurned(crew.get(i));
                check(Math.abs(crew.get(i).yBodyRot - ship.getYRot()) < 1e-3, "body faces the nose");
            }
            for (var p : crew) p.stopRiding();
            ship.discard();
        }
        h.succeed();
    }

    /** The road to Halcyon: a 20-minute jump (16 with an Ion Drive), only for a Wayfarer, cheaper with the drive. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void interstellarJumpFollowsItsRules(GameTestHelper h) {
        var halcyonOrbit = new com.starhaven.world.Planet("test_halcyon_orbit", "test_halcyon", true, com.starhaven.world.Planets.SATURN_ORBIT_KEY,
            false, 0.0, 100, 0, com.starhaven.world.Planets.HALCYON, 1.0);
        var sol = com.starhaven.world.Planets.SATURN_ORBIT;
        check(com.starhaven.world.Planets.interstellar(sol, halcyonOrbit) && !com.starhaven.world.Planets.interstellar(sol, com.starhaven.world.Planets.MARS),
            "only Sun↔Halcyon is interstellar");
        check(com.starhaven.world.Planets.transitTicks(sol, halcyonOrbit) == 20 * 60 * 20, "20 minutes");
        var bare = new com.starhaven.space.ShipStats(com.starhaven.space.ShipClass.WAYFARER, java.util.Set.of());
        var drive = new com.starhaven.space.ShipStats(com.starhaven.space.ShipClass.WAYFARER,
            java.util.Set.of(com.starhaven.space.Upgrade.INTERSTELLAR_DRIVE, com.starhaven.space.Upgrade.ION_DRIVE));
        int full = com.starhaven.config.StarhavenConfig.TRAVEL_TIME_PERCENT.get();
        int t = com.starhaven.space.Travel.ticks(sol, halcyonOrbit, drive);
        check(Math.abs(t - 20 * 60 * 20 * 0.8 * full / 100.0) < 2, "Ion Drive: 16 minutes (" + t + ")");
        int costBare = bare.fuelCost(sol, halcyonOrbit), costDrive = drive.fuelCost(sol, halcyonOrbit);
        check(costDrive * 2 <= drive.fuelCapacity(), "with the drive a full Wayfarer can go and come back: " + costDrive + " of " + drive.fuelCapacity());
        check(costDrive < costBare / 2, "the fold field cuts the fuel: " + costDrive + " vs " + costBare);
        check(!com.starhaven.space.Upgrade.INTERSTELLAR_DRIVE.fits(com.starhaven.space.ShipClass.CONDOR)
            && com.starhaven.space.Upgrade.INTERSTELLAR_DRIVE.fits(com.starhaven.space.ShipClass.WAYFARER), "Wayfarer only");
        check(com.starhaven.crew.Crews.isResearch(com.starhaven.capstone.InterstellarNavArray.ROUTE), "crews share the route");
        check(!com.starhaven.capstone.DeepSpaceRelay.rightPlace(h.getLevel()), "the relay only aligns in Saturn orbit");
        h.succeed();
    }

    /** Elevator Pads: jump rides to the next pad up with room to stand, sneak rides down; a blocked pad is skipped. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void elevatorPadsRideUpAndDown(GameTestHelper h) {
        var pad = com.starhaven.registry.ModBlocks.HABITAT_ELEVATOR;
        h.setBlock(2, 1, 2, pad);
        h.setBlock(2, 5, 2, pad);
        h.setBlock(2, 6, 2, net.minecraft.world.level.block.Blocks.STONE);   // blocks standing on the pad at 5
        h.setBlock(2, 9, 2, pad);
        var p = h.makeMockServerPlayerInLevel();
        net.minecraft.core.BlockPos low = h.absolutePos(new net.minecraft.core.BlockPos(2, 1, 2));
        p.setPos(low.getX() + 0.5, low.getY() + 1, low.getZ() + 0.5);
        check(com.starhaven.habitat.Elevators.padUnder(p) != null, "standing on a pad");
        net.minecraft.core.BlockPos up = com.starhaven.habitat.Elevators.next(h.getLevel(), low, true, p);
        check(up != null && up.getY() == low.getY() + 8, "skips the blocked pad: " + up);
        check(com.starhaven.habitat.Elevators.next(h.getLevel(), low, false, p) == null, "nothing below the bottom pad");
        com.starhaven.habitat.Elevators.ride(p, true);
        check(Math.abs(p.getY() - (low.getY() + 9)) < 0.01, "rode up: " + p.getY());
        check(com.starhaven.registry.ModItems.SPACE_RATION.components().has(net.minecraft.core.component.DataComponents.FOOD), "rations are food");
        h.succeed();
    }

    /** Battery Banks (and the other Stage 3 power blocks) conduct: a row of banks is one grid. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 60)
    public void batteryBanksInARowFormOneGrid(GameTestHelper h) {
        for (String id : new String[]{"battery_bank", "fuel_cell_generator", "water_extractor", "atmospheric_processor"}) {
            var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(com.starhaven.Starhaven.id(id));
            check(block.defaultBlockState().is(com.starhaven.registry.ModTags.POWER_CONDUCTORS), id + " conducts");
        }
        net.minecraft.core.BlockPos m = new net.minecraft.core.BlockPos(1, 1, 1);
        h.setBlock(m, com.starhaven.registry.ModBlocks.ARC_FURNACE);
        for (int i = 1; i <= 3; i++) {
            h.setBlock(m.east(i), com.starhaven.registry.ModBlocks.BATTERY_BANK);
            ((com.starhaven.machine.BatteryBlockEntity) h.getBlockEntity(m.east(i))).setStored(1000);
        }
        h.runAfterDelay(5, () -> {
            var grid = com.starhaven.power.PowerGrids.of(h.getLevel()).gridAt(h.getLevel(), h.absolutePos(m));
            check(grid.capacity() == 3 * com.starhaven.machine.BatteryBlockEntity.BANK_CAPACITY, "three banks in one grid: " + grid.capacity());
            h.succeed();
        });
    }
}
