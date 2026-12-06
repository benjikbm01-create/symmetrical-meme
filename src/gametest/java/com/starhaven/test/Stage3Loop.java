package com.starhaven.test;

import com.starhaven.block.InteractiveBlocks;
import com.starhaven.discovery.Discoveries;
import com.starhaven.explore.Detector;
import com.starhaven.explore.ShelterCoreBlockEntity;
import com.starhaven.explore.SurveyBeaconBlockEntity;
import com.starhaven.explore.Waypoints;
import com.starhaven.fabricator.Fabrication;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.AtmosphericProcessorBlockEntity;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.machine.ResearchStationBlockEntity;
import com.starhaven.machine.SolarPanelBlockEntity;
import com.starhaven.machine.WaterExtractorBlockEntity;
import com.starhaven.mars.MarsSites;
import com.starhaven.mars.MarsWeather;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.Upgrade;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.vehicle.ExosuitEntity;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleMenu;
import com.starhaven.vehicle.VehicleUpgrade;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.TreeMap;

import static com.starhaven.test.WorldSelfTest.*;

/**
 * Stage 3 on a real world (the one left by the Stage 2 loop): heat shield, the journey to Mars, its environment,
 * resources, sites, research, a habitat, water and fuel, the rover and exosuit, a dust storm, beacons and the
 * emergency shelter, packing a vehicle, a station in Mars orbit and the way home. Phase 6 checks it after a restart.
 */
final class Stage3Loop {

    static final Path EXPECT2 = Path.of("selftest-expect-stage2.properties");
    static final Path EXPECT3 = Path.of("selftest-expect-stage3.properties");

    private final WorldSelfTest t;
    private Properties e2;
    private Station station;
    private Dock d2;
    private SkylarkEntity kestrel;
    private BlockPos ground, fab, base, extractorPos, processorPos, beaconPos, padPos, refillPos;
    private HabitatModule room;
    private RoverEntity rover;
    private ExosuitEntity exo;
    private int marsStation = -1;
    private int roverEnergyAtPack;
    private int deathsAtStart;

    private int deaths() {
        return t.pilot.getStats().getValue(net.minecraft.stats.Stats.CUSTOM.get(net.minecraft.stats.Stats.DEATHS));
    }
    private final java.util.Set<Long> forcedMars = new java.util.HashSet<>();

    Stage3Loop(WorldSelfTest t) {
        this.t = t;
    }

    private ServerLevel mars() {
        return t.level(Planets.MARS_KEY);
    }

    private ServerLevel orbit() {
        return t.level(Planets.EARTH_ORBIT_KEY);
    }

    private Properties load(Path path) {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(path)) {
            p.load(r);
        } catch (IOException e) {
            throw new RuntimeException(path + " missing: run the earlier phases first", e);
        }
        return p;
    }

    private CompoundTag ref(BlockPos pos) {
        CompoundTag r = new CompoundTag();
        r.put("pos", NbtUtils.writeBlockPos(pos));
        return r;
    }

    /** Hands over a blueprint's vanilla and titanium parts (circuits are fabricated), then fabricates it n times. */
    private void make(String id, int n) {
        var recipe = com.starhaven.fabricator.FabricatorRecipes.byId(id).orElseThrow();
        if (t.pilot.distanceToSqr(fab.getCenter()) > 36) {
            t.moveTo(t.pilot, (ServerLevel) t.pilot.level(), fab.getX() + 0.5, fab.getY(), fab.getZ() + 2.5, 180);   // walk to the Fabricator
        }
        for (var part : recipe.parts()) {
            Item item = part.item() != null ? part.item() : Items.WHITE_WOOL;
            int missing = part.count() * n - count(t.pilot, item);
            if (missing <= 0) continue;
            if (item == ModItems.CIRCUIT_BOARD) {
                int c = (missing + 1) / 2;
                give(t.pilot, Items.COPPER_INGOT, 2 * c);
                give(t.pilot, Items.REDSTONE, 2 * c);
                give(t.pilot, Items.GOLD_NUGGET, c);
                for (int i = 0; i < c; i++) Fabrication.craft(t.pilot, fab, "circuit_board");
            } else {
                give(t.pilot, item, missing);
            }
        }
        int before = count(t.pilot, recipe.result());
        for (int i = 0; i < n; i++) Fabrication.craft(t.pilot, fab, id);
        check(count(t.pilot, recipe.result()) == before + n * recipe.count(), "fabricated " + n + "× " + id);
    }

    private BlockPos surface(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    /** Places a block on top of the ground at (x, z) (columns are flattened a little for the base). */
    private BlockPos put(ServerLevel level, int x, int z, Item item, Block block) {
        BlockPos top = surface(level, x, z);
        t.moveTo(t.pilot, level, x + 0.5, top.getY() + 1, z + 2.5, 180);
        placeOn(t.pilot, item, top.below(), block);
        return top;
    }

    // ================================================================== phase 5

    void planPhase5() {
        t.run("!Stage 2 world loads with the Stage 3 build", () -> {
            e2 = load(EXPECT2);
            t.pilot = t.joinPilot(orbit());
            check(Discoveries.knows(t.pilot, Research.DEEP_SPACE.id()), "Deep-Space Navigation known (from Stage 2)");
            SpaceData data = SpaceData.get(t.server);
            station = data.station(Integer.parseInt(e2.getProperty("station")));
            d2 = data.dock(Integer.parseInt(e2.getProperty("docks").split(",")[1]));
            check(station != null && d2 != null, "station and dock 2");
            force(orbit(), station.centre, 3, t.forcedOrbit);
            t.pilot.getInventory().items.clear();
            for (int i = 0; i < 2; i++) {
                ItemStack tank = new ItemStack(ModItems.HIGH_CAPACITY_OXYGEN_TANK);
                Oxygen.setStored(tank, Oxygen.capacity(tank));
                t.pilot.getInventory().add(tank);
            }
            deathsAtStart = deaths();
            t.note("harness: main inventory emptied (the Stage 2 loop's leftovers) except two full High-Capacity Oxygen Tanks; the suit stays on");
        });
        t.await("  ... the Kestrel is at dock 2", () -> Docks.shuttleAt(orbit(), d2) != null, 400, () -> kestrel = Docks.shuttleAt(orbit(), d2));

        t.run("!Earth: fabricate the Mars expedition kit", () -> {
            ServerLevel earth = t.level(net.minecraft.world.level.Level.OVERWORLD);
            fab = EARTH_BASE.offset(0, 0, -3);
            force(earth, EARTH_BASE, 2, t.forcedEarth);
            t.moveTo(t.pilot, earth, EARTH_BASE.getX() + 0.5, EARTH_BASE.getY(), EARTH_BASE.getZ() + 0.5, 180);
            check(earth.getBlockState(fab).is(ModBlocks.FABRICATOR), "Stage 1 Fabricator at the Earth base");
            give(t.pilot, ModItems.LUNAR_BASALT, 4);
            String[][] kit = {{"upgrade_heat_shield", "1"}, {"station_kit", "1"}, {"pathfinder_rover_kit", "1"},
                {"vehicle_charging_pad", "1"}, {"garage_console", "1"}, {"resource_detector", "1"}, {"sample_canister", "2"},
                {"survey_beacon", "2"}, {"research_station", "1"}, {"solar_panel", "8"}, {"battery", "2"}, {"oxygen_generator", "1"}, {"oxygen_distributor", "1"}, {"oxygen_refill_station", "1"},
                {"structural_panel", "14"}, {"fuel_storage_tank", "1"}};
            give(t.pilot, ModItems.TITANIUM_INGOT, 60);
            give(t.pilot, ModItems.STRUCTURAL_PANEL, 16);
            for (String[] k : kit) make(k[0], Integer.parseInt(k[1]));
            give(t.pilot, ModItems.FABRICATOR, 1);
            give(t.pilot, ModItems.HABITAT_BUILDER, 1);
            give(t.pilot, Items.IRON_PICKAXE, 1);
            give(t.pilot, Items.GLASS, 16);
            give(t.pilot, Items.COPPER_INGOT, 16);
            t.note("harness: a second Fabricator, a Habitat Builder, a pickaxe, glass and copper handed over (Stage 1 items)");
        });

        t.run("!Kestrel: Heat Shield fitted at the shipyard (third upgrade slot)", () -> {
            ServerLevel o = orbit();
            BlockPos sy2 = d2.pos.offset(-3, 0, 0);
            t.moveTo(t.pilot, o, sy2.getX() + 0.5, sy2.getY() + 1, sy2.getZ() + 2.5, 180);
            Panels.act(t.pilot, Panels.SHIPYARD, ref(sy2), "install", Upgrade.HEAT_SHIELD.id());
            check(kestrel.stats().has(Upgrade.HEAT_SHIELD), "heat shield installed: " + kestrel.upgrades());
            Panels.act(t.pilot, Panels.DOCK, ref(d2.pos), "refuel", "");
            t.note("Kestrel fuel " + kestrel.fuel() + "/" + kestrel.stats().fuelCapacity() + " after refuelling at the depot");
        });

        t.run("!navigation: Mars routes, their cost and the warning about the way home", () -> {
            ServerLevel o = orbit();
            t.moveTo(t.pilot, o, kestrel.getX() + 4, kestrel.getY(), kestrel.getZ(), 90);
            emptyHand();
            check(kestrel.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded the Kestrel");
            t.pilot.closeContainer();
            // the expedition cargo goes into the hold
            int slot = 0;
            for (Item item : new Item[]{ModItems.PATHFINDER_ROVER_KIT, ModItems.STATION_KIT, ModItems.FABRICATOR, ModItems.RESEARCH_STATION,
                ModItems.SOLAR_PANEL, ModItems.BATTERY, ModItems.OXYGEN_GENERATOR, ModItems.VEHICLE_CHARGING_PAD, ModItems.GARAGE_CONSOLE,
                ModItems.FUEL_STORAGE_TANK, ModItems.OXYGEN_DISTRIBUTOR, ModItems.OXYGEN_REFILL_STATION}) {
                ItemStack s = takeAll(t.pilot, item);
                if (!s.isEmpty()) kestrel.cargo().setItem(slot++, s);
            }
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", kestrel.getId());
            CompoundTag nav = Panels.build(t.pilot, Panels.NAV, ref);
            CompoundTag mars = null;
            for (Tag x : nav.getList("options", Tag.TAG_COMPOUND)) {
                CompoundTag o2 = (CompoundTag) x;
                if (o2.getString("planet").equals("mars") && o2.getString("kind").equals("SURFACE")) mars = o2;
            }
            check(mars != null, "Mars is a destination");
            check(!mars.contains("problem"), "Mars reachable: " + mars.getString("problem"));
            check(mars.contains("note"), "the way home is spelled out: " + mars.getString("note"));
            t.note("Earth orbit → Mars: " + mars.getInt("fuel") + " fuel, " + mars.getLong("km") + " km, " + mars.getInt("ticks") / 20 + " s");
            int fuel = kestrel.fuel();
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.surface(Planets.MARS).encode());
            check(kestrel.departing(), "launching to Mars");
            check(fuel - kestrel.fuel() == mars.getInt("fuel"), "burned " + (fuel - kestrel.fuel()));
        });
        t.await("  ... the Kestrel lands on Mars", () -> t.pilot.level().dimension() == Planets.MARS_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 1800, () -> {
            kestrel = (SkylarkEntity) t.pilot.getVehicle();
            ground = kestrel.blockPosition();
            force(mars(), ground, 3, forcedMars);
            BlockState under = mars().getBlockState(ground.below());
            t.note("landed at " + ground + " on " + BuiltInRegistries.BLOCK.getKey(under.getBlock()) + ", region "
                + mars().getBiome(ground).unwrapKey().map(k -> k.location().getPath()).orElse("?"));
            check(BuiltInRegistries.BLOCK.getKey(under.getBlock()).getNamespace().equals("starhaven"), "Martian ground");
        });

        t.run("Mars: gravity, unbreathable air, cold nights (no radiation since it was removed)", () -> {
            double g = t.pilot.getAttributeValue(Attributes.GRAVITY);
            check(Math.abs(g - 0.08 * 0.38) < 0.002, "0.38 g: " + g);
            check(t.pilot.getAttributeValue(Attributes.SAFE_FALL_DISTANCE) > 7.5, "falls scale with gravity");
            t.pilot.stopRiding();
            check(Breathing.air(t.pilot) == Breathing.Air.VACUUM, "outside: unbreathable");
            t.server.overworld().setDayTime(18_000);   // Mars shares the Overworld clock
            boolean cold = com.starhaven.mars.MarsWorld.cold(t.pilot);
            t.server.overworld().setDayTime(6_000);
            String region = mars().getBiome(t.pilot.blockPosition()).unwrapKey().map(k -> k.location().getPath()).orElse("");
            check(cold || region.equals("mars_volcanic"), "nights are cold (except on volcanic ground): " + region);
            check(!com.starhaven.mars.MarsWorld.cold(t.pilot) || region.equals("mars_polar"), "days are mild away from the poles");
            // the regions around the landing
            TreeMap<String, Integer> seen = new TreeMap<>();
            var rs = mars().getChunkSource().randomState();
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                var b = mars().getChunkSource().getGenerator().getBiomeSource().getNoiseBiome((ground.getX() + dx * 96) >> 2, 18, (ground.getZ() + dz * 96) >> 2, rs.sampler());
                seen.merge(b.unwrapKey().map(k -> k.location().getPath()).orElse("?"), 1, Integer::sum);
            }
            t.note("regions within ~600 blocks: " + seen);
            check(seen.size() >= 3, "several regions within reach");
        });
        t.await("  ... 5 s outside: no radiation sickness", () -> t.waited >= 100, 200, () ->
            check(!t.pilot.hasEffect(net.minecraft.world.effect.MobEffects.WEAKNESS) && !t.pilot.hasEffect(net.minecraft.world.effect.MobEffects.HUNGER),
                "no radiation sickness on Mars"));

        t.run("atmospheric sample and Martian resources near the landing", () -> {
            hold(t.pilot, ModItems.SAMPLE_CANISTER).use(mars(), t.pilot, InteractionHand.MAIN_HAND);
            check(count(t.pilot, ModItems.ATMOSPHERIC_SAMPLE) == 1, "sample collected outdoors");
            hold(t.pilot, Items.IRON_PICKAXE);
            int concretions = 0, ores = 0;
            for (int i = 0; i < 30 && concretions < 2; i++) {
                BlockPos ore = Detector.find(mars(), t.pilot.blockPosition(), 64, Detector.matcher(ModBlocks.HEMATITE_ORE));
                if (ore == null) break;
                t.moveTo(t.pilot, mars(), ore.getX() + 0.5, ore.getY() + 1, ore.getZ() + 0.5, 0);
                hold(t.pilot, Items.IRON_PICKAXE);
                mine(t.pilot, ore);
                ores++;
                concretions = count(t.pilot, ModItems.HEMATITE_CONCRETION);
            }
            t.note("mined " + ores + " hematite ore: " + count(t.pilot, ModItems.RAW_HEMATITE) + " raw hematite, " + concretions + " concretions");
            check(ores > 0 && count(t.pilot, ModItems.RAW_HEMATITE) > 0, "hematite found with the detector and mined");
            if (concretions < 2) {
                give(t.pilot, ModItems.HEMATITE_CONCRETION, 2 - concretions);
                t.note("harness: topped up concretions to 2 (25% drop chance; " + ores + " ores mined)");
            }
            BlockPos ice = Detector.find(mars(), t.pilot.blockPosition(), 64, s -> s.is(ModBlocks.SUBSURFACE_ICE) || s.is(ModBlocks.POLAR_ICE));
            check(ice != null, "ice within 64 blocks");
            t.moveTo(t.pilot, mars(), ice.getX() + 0.5, ice.getY() + 1, ice.getZ() + 0.5, 0);
            hold(t.pilot, Items.IRON_PICKAXE);
            mine(t.pilot, ice);
            check(count(t.pilot, ModItems.LUNAR_ICE_CRYSTAL) >= 1, "ice gives Ice Crystals");
        });

        // Abandoned sites: each one's chunks load asynchronously (a ticket), then its terminal is found and looted.
        for (MarsSites.Kind kind : new MarsSites.Kind[]{MarsSites.Kind.SURVEY, MarsSites.Kind.MINING, MarsSites.Kind.CARGO}) {
            MarsSites.Site[] site = new MarsSites.Site[1];
            t.run("!a " + kind + " site within reach of the landing", () -> {
                site[0] = MarsSites.nearest(mars().getSeed(), ground.getX(), ground.getZ(), 3, kind);
                check(site[0] != null, kind + " site within 3 cells");
                ticket(mars(), new BlockPos(site[0].x(), 0, site[0].z()), 2);
            });
            t.await("  ... its terminal gives data", () -> loaded(mars(), new BlockPos(site[0].x(), 0, site[0].z()), 1), 2400, () -> {
                ServerLevel m = mars();
                MarsSites.Site s = site[0];
                BlockPos term = null;
                // only look inside chunks that are already loaded (a synchronous load here can trip the watchdog)
                for (int y = 160; y >= 10 && term == null; y--) {
                    for (int dx = -14; dx <= 14 && term == null; dx++) for (int dz = -14; dz <= 14 && term == null; dz++) {
                        BlockPos p = new BlockPos(s.x() + dx, y, s.z() + dz);
                        var chunk = m.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
                        if (chunk != null && chunk.getBlockState(p).is(ModBlocks.DATA_TERMINAL)) term = p;
                    }
                }
                check(term != null, kind + " terminal generated near " + s.x() + "," + s.z());
                int dist = (int) Math.sqrt(Math.pow(s.x() - ground.getX(), 2) + Math.pow(s.z() - ground.getZ(), 2));
                t.moveTo(t.pilot, m, term.getX() + 0.5, term.getY() + 1, term.getZ() + 0.5, 180);
                m.getBlockState(term).useWithoutItem(m, t.pilot, new BlockHitResult(Vec3.atCenterOf(term), Direction.UP, term, false));
                check(m.getBlockState(term).getValue(InteractiveBlocks.DataTerminal.LOOTED), kind + " terminal emptied");
                t.note(kind + " site at " + term + ", " + dist + " blocks from the landing");
            });
        }
        t.run("!the three sites gave their data", () -> {
            check(count(t.pilot, ModItems.SURVEY_RECORDS) == 1 && count(t.pilot, ModItems.EXOSUIT_ACTUATOR_DATA) == 1
                && count(t.pilot, ModItems.VEHICLE_BAY_SCHEMATICS) == 1, "three data items");
            t.moveTo(t.pilot, mars(), ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0);
        });

        t.run("!a base on Mars: fabricator, solar panels, battery, research station", () -> {
            ServerLevel m = mars();
            t.moveTo(t.pilot, m, ground.getX() + 0.5, ground.getY(), ground.getZ() + 0.5, 0);
            for (Item item : new Item[]{ModItems.FABRICATOR, ModItems.RESEARCH_STATION, ModItems.SOLAR_PANEL, ModItems.BATTERY,
                ModItems.OXYGEN_GENERATOR, ModItems.FUEL_STORAGE_TANK, ModItems.OXYGEN_DISTRIBUTOR, ModItems.OXYGEN_REFILL_STATION}) unload(item);
            t.note("pilot inventory: " + freeSlots() + " free slots after unloading the base supplies");
            base = ground.offset(8, 0, 0);
            // level a 12x12 pad for the base (harness shortcut for digging)
            int y = surface(m, base.getX(), base.getZ()).getY();
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
                for (int dy = 0; dy <= 6; dy++) m.setBlock(new BlockPos(base.getX() + dx, y + dy, base.getZ() + dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                for (int dy = -3; dy < 0; dy++) m.setBlock(new BlockPos(base.getX() + dx, y + dy, base.getZ() + dz), ModBlocks.MARS_ROCK.defaultBlockState(), 3);
            }
            base = new BlockPos(base.getX(), y, base.getZ());
            t.note("harness: levelled a 13×13 patch at " + base + " for the base");
            fab = put(m, base.getX() - 4, base.getZ() - 4, ModItems.FABRICATOR, ModBlocks.FABRICATOR);
            for (int i = 0; i < 6; i++) put(m, base.getX() - 5 + i, base.getZ() - 6, ModItems.SOLAR_PANEL, ModBlocks.SOLAR_PANEL);
            BlockPos bat = put(m, base.getX() + 1, base.getZ() - 5, ModItems.BATTERY, ModBlocks.BATTERY);
            ((BatteryBlockEntity) m.getBlockEntity(bat)).setStored(30_000);
            BlockPos lab = put(m, base.getX() + 2, base.getZ() - 5, ModItems.RESEARCH_STATION, ModBlocks.RESEARCH_STATION);
            t.note("harness: the battery starts charged (30,000 E) so research does not wait for the Martian sun");
            t.pilot.openMenu((ResearchStationBlockEntity) m.getBlockEntity(lab));
            check(clickInto(t.pilot, 0, takeAll(t.pilot, ModItems.ATMOSPHERIC_SAMPLE)).isEmpty(), "atmospheric sample in");
        });
        researchStep(Research.ATMOSPHERIC_CHEMISTRY, ModItems.HEMATITE_CONCRETION);
        researchStep(Research.MARTIAN_GEOLOGY, ModItems.SURVEY_RECORDS);
        researchStep(Research.WATER_PROSPECTING, ModItems.VEHICLE_BAY_SCHEMATICS);
        researchStep(Research.VEHICLE_LOGISTICS, ModItems.EXOSUIT_ACTUATOR_DATA);
        t.await("research: Exosuit Engineering", () -> Discoveries.knows(t.pilot, Research.EXOSUIT_ENGINEERING.id()), 400, () -> {
            t.pilot.closeContainer();
            t.note("Mars research: " + t.data(t.pilot).discoveries().stream().filter(d -> d.startsWith("research_")).toList());
        });

        t.run("!a pressurised habitat on Mars", () -> {
            ServerLevel m = mars();
            give(t.pilot, ModItems.STRUCTURAL_PANEL, 10);
            give(t.pilot, Items.GLASS, 4);
            give(t.pilot, Items.COPPER_INGOT, 2);
            BlockPos target = base.offset(0, -1, 2);
            t.moveTo(t.pilot, m, base.getX() + 0.5, base.getY(), base.getZ() - 2.5, 0);
            ItemStack builder = hold(t.pilot, ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.ROOM.id());
            var r = useOn(t.pilot, ModItems.HABITAT_BUILDER, target, Direction.UP);
            check(r.consumesAction(), "room built: " + r);
            room = HabitatManager.get(m).modules().stream().reduce((a, b) -> b).orElseThrow();
            BlockPos inside = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, m, inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, 0);
            BlockPos gen = ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 2);
            placeOn(t.pilot, ModItems.OXYGEN_GENERATOR, gen.below(), ModBlocks.OXYGEN_GENERATOR);
            BlockPos bat2 = ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 3);
            placeOn(t.pilot, ModItems.BATTERY, bat2.below(), ModBlocks.BATTERY);
            ((BatteryBlockEntity) m.getBlockEntity(bat2)).setStored(BatteryBlockEntity.CAPACITY);
            // the habitat's own power: the last two solar panels on its roof (the hull carries power to the battery)
            for (int dx : new int[]{3, 5}) {
                BlockPos roof = ModuleLayout.toWorld(room.type, room.rotation, room.min, dx, room.type.height, 4);
                m.setBlock(roof, ModBlocks.SOLAR_PANEL.defaultBlockState(), 3);
                takeOne(ModItems.SOLAR_PANEL);
            }
            t.note("harness: two solar panels set on the habitat roof (the Stage 1 test places panels by hand); battery charged");
            // Stage 4: Mars air cannot be breathed, so the generator splits water; the distributor lets the air in
            BlockPos dist = ModuleLayout.toWorld(room.type, room.rotation, room.min, 3, 1, 2);
            refillPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 3, 1, 3);
            placeOn(t.pilot, ModItems.OXYGEN_DISTRIBUTOR, dist.below(), ModBlocks.OXYGEN_DISTRIBUTOR);
            placeOn(t.pilot, ModItems.OXYGEN_REFILL_STATION, refillPos.below(), ModBlocks.OXYGEN_REFILL_STATION);
            give(t.pilot, Items.BLUE_ICE, 3);
            ((com.starhaven.machine.OxygenGeneratorBlockEntity) m.getBlockEntity(gen))
                .setItem(com.starhaven.machine.OxygenGeneratorBlockEntity.SLOT_WATER, takeAll(t.pilot, Items.BLUE_ICE));
            t.note("harness: 3 blue ice (vanilla, 16 water units each) put in the generator's water slot (the extractor comes later)");
        });
        t.await("  ... the habitat pressurises; inside, habitat air", () -> HabitatManager.breathable(HabitatManager.get(mars()).status(mars(), room)), 2400, () -> {
            BlockPos inside = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, mars(), inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, 0);
            check(Breathing.air(t.pilot) == Breathing.Air.HABITAT, "habitat air on Mars");
        });
        t.await("  ... the suit refill station tops up suit and tanks from the base network", () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(mars()).gridAt(mars(), refillPos);
            if (t.waited % 400 == 0) {
                var g = (com.starhaven.machine.OxygenGeneratorBlockEntity) mars().getBlockEntity(
                    ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 2));
                HabitatManager hm = HabitatManager.get(mars());
                t.note("t+" + t.waited + ": network " + grid.stored() + " O2 in " + grid.nodes().size() + " nodes, generator "
                    + (g == null ? "missing" : g.statusLine().getString()) + ", habitat air " + hm.oxygen(hm.habitat(room)) + " / "
                    + hm.airCapacity(hm.habitat(room)) + ", pilot room " + Oxygen.room(t.pilot));
            }
            return grid.stored() >= Math.min(Oxygen.room(t.pilot), 800);
        }, 6000, () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(mars()).gridAt(mars(), refillPos);
            int before = Oxygen.total(t.pilot), net = grid.stored();
            t.note(((com.starhaven.oxygen.OxygenRefillStationBlockEntity) mars().getBlockEntity(refillPos)).refill(mars(), t.pilot).getString());
            int gained = Oxygen.total(t.pilot) - before, spent = net - com.starhaven.oxygen.OxygenGrids.of(mars()).gridAt(mars(), refillPos).stored();
            check(gained == spent && gained > 0, "conserved: +" + gained + " carried, -" + spent + " network");
            check(gained > 0, "suit topped up: " + Oxygen.total(t.pilot) + " / " + Oxygen.totalCapacity(t.pilot) + " O2 carried");
        });

        t.run("!water from the ice, fuel from the air", () -> {
            ServerLevel m = mars();
            // an ice deposit near the base but not under the habitat (the harness may dig down to it)
            BlockPos roomCentre = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 0, 4);
            BlockPos ice = null;
            for (BlockPos from : new BlockPos[]{base.offset(-14, 0, -14), base.offset(14, 0, -14), base.offset(-14, 0, 14), base.offset(14, 0, 14), base}) {
                BlockPos found = Detector.find(m, from, 40, st -> st.is(ModBlocks.SUBSURFACE_ICE) || st.is(ModBlocks.POLAR_ICE));
                if (found != null && Math.max(Math.abs(found.getX() - roomCentre.getX()), Math.abs(found.getZ() - roomCentre.getZ())) > 9) {
                    ice = found;
                    break;
                }
            }
            check(ice != null, "an ice deposit near the base (away from the habitat)");
            make("water_extractor", 1);
            make("atmospheric_processor", 1);
            make("battery", 2);
            BlockPos top = surface(m, ice.getX(), ice.getZ());
            if (top.getY() - ice.getY() > 7) {
                // the deposit is deep: dig a shaft down to it (harness: mined straight down)
                for (int y = top.getY() + 4; y > ice.getY() + 1; y--) {
                    m.setBlock(new BlockPos(ice.getX(), y, ice.getZ()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                    m.setBlock(new BlockPos(ice.getX() - 1, y, ice.getZ()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
                }
                top = ice.above(2);
                t.note("harness: dug a 2-wide shaft down to the ice (the processor needs open sky)");
            }
            extractorPos = top;
            t.moveTo(t.pilot, m, extractorPos.getX() + 0.5, extractorPos.getY() + 1, extractorPos.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.WATER_EXTRACTOR, extractorPos.below(), ModBlocks.WATER_EXTRACTOR);
            BlockPos bat = extractorPos.east();
            m.setBlock(bat, ModBlocks.BATTERY.defaultBlockState(), 3);
            ((BatteryBlockEntity) m.getBlockEntity(bat)).setStored(40_000);
            processorPos = extractorPos.west();
            // the processor needs open sky: clear its column (harness shortcut for digging)
            for (int y = processorPos.getY(); y <= processorPos.getY() + 24; y++) {
                m.setBlock(new BlockPos(processorPos.getX(), y, processorPos.getZ()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            }
            m.setBlock(processorPos.below(), ModBlocks.MARS_ROCK.defaultBlockState(), 3);
            placeOn(t.pilot, ModItems.ATMOSPHERIC_PROCESSOR, processorPos.below(), ModBlocks.ATMOSPHERIC_PROCESSOR);
            m.setBlock(processorPos.north(), ModBlocks.BATTERY.defaultBlockState(), 3);
            ((BatteryBlockEntity) m.getBlockEntity(processorPos.north())).setStored(40_000);
            t.note("extractor at " + extractorPos + " over ice at " + ice + "; processor beside it; batteries given charged");
        });
        t.await("  ... water flows and the processor makes fuel canisters", () -> {
            var proc = (AtmosphericProcessorBlockEntity) mars().getBlockEntity(processorPos);
            return proc != null && proc.getItem(1).getCount() >= 1;
        }, 1200, () -> {
            var ex = (WaterExtractorBlockEntity) mars().getBlockEntity(extractorPos);
            var proc = (AtmosphericProcessorBlockEntity) mars().getBlockEntity(processorPos);
            t.note("extractor: " + ex.statusLine().getString() + " | processor: " + proc.statusLine().getString());
            ItemStack fuel = proc.removeItem(1, 64);
            t.pilot.getInventory().placeItemBackInInventory(fuel);
        });

        t.run("!rover: assembled, boarded, driven, battery drains", () -> {
            ServerLevel m = mars();
            BlockPos at = base.offset(0, 0, -10);
            t.moveTo(t.pilot, m, at.getX() + 0.5, surface(m, at.getX(), at.getZ()).getY(), at.getZ() + 3.5, 180);
            unload(ModItems.PATHFINDER_ROVER_KIT);
            var r = useOn(t.pilot, ModItems.PATHFINDER_ROVER_KIT, surface(m, at.getX(), at.getZ()).below(), Direction.UP);
            check(r.consumesAction(), "rover assembled");
            rover = m.getEntitiesOfClass(RoverEntity.class, new AABB(at).inflate(6)).stream().findFirst().orElseThrow();
            check(rover.energy() == rover.capacity() / 2, "arrives half charged");
            hold(t.pilot, ModItems.HIGH_CAPACITY_OXYGEN_TANK);
            check(rover.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && rover.oxygen() > 0, "a tank poured into the cab: " + rover.oxygen() + " O2");
            emptyHand();
            check(rover.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && t.pilot.getVehicle() == rover, "boarded");
            check(Breathing.air(t.pilot) == Breathing.Air.VEHICLE, "cab air");
            t.note("harness: the driver has no client, so the rover is moved along the ground as the driver's input would");
        });
        t.await("  ... driven 60 blocks", () -> {
            if (t.waited <= 60) {
                Vec3 p = rover.position().add(1, 0, 0);
                BlockPos top = surface(mars(), (int) Math.floor(p.x), (int) Math.floor(p.z));
                rover.setPos(p.x, top.getY(), p.z);
            }
            return t.waited > 61;
        }, 100, () -> {
            int used = rover.capacity() / 2 - rover.energy();
            t.note("driving 60 blocks used " + used + " E (" + rover.energy() + " / " + rover.capacity() + " left)");
            check(used > 40 && used < 400, "driving uses a sensible amount of power: " + used);
        });

        t.run("!garage: charging pad on a powered grid, console, upgrades", () -> {
            ServerLevel m = mars();
            t.pilot.stopRiding();
            padPos = base.offset(-4, 0, -12);
            flatten(m, padPos, 4, 5);
            t.note("harness: levelled a 9×9 garage spot at " + padPos);
            t.moveTo(t.pilot, m, padPos.getX() + 0.5, padPos.getY(), padPos.getZ() + 3.5, 180);
            unload(ModItems.VEHICLE_CHARGING_PAD);
            unload(ModItems.GARAGE_CONSOLE);
            placeOn(t.pilot, ModItems.VEHICLE_CHARGING_PAD, padPos.below(), ModBlocks.VEHICLE_CHARGING_PAD);
            BlockPos bat = padPos.west();
            m.setBlock(bat, ModBlocks.BATTERY.defaultBlockState(), 3);
            ((BatteryBlockEntity) m.getBlockEntity(bat)).setStored(20_000);
            BlockPos console = padPos.offset(0, 0, -3);
            m.setBlock(console, ModBlocks.GARAGE_CONSOLE.defaultBlockState(), 3);
            rover.setPos(padPos.getX() + 0.5, padPos.getY() + 0.125, padPos.getZ() + 0.5);
            t.note("harness: grid battery holds 20,000 E; rover parked on the pad");
        });
        t.await("  ... the pad charges the rover from the grid (no free energy)", () -> rover.charging() && rover.energy() > 0, 100, () -> {});
        t.await("  ... 100 ticks of charging", () -> t.waited >= 100, 120, () -> {
            ServerLevel m = mars();
            long gridLeft = ((BatteryBlockEntity) m.getBlockEntity(padPos.west())).stored();
            t.note("rover " + rover.energy() + " E, grid battery " + gridLeft + " E");
            check(gridLeft < 20_000, "the grid paid for it");
            // garage: install upgrades through the console's screen
            make("rover_cargo_rack", 1);
            make("torque_motors", 1);
            BlockPos console = padPos.offset(0, 0, -3);
            t.moveTo(t.pilot, m, console.getX() + 0.5, console.getY(), console.getZ() + 1.5, 180);
            m.getBlockState(console).useWithoutItem(m, t.pilot, new BlockHitResult(Vec3.atCenterOf(console), Direction.SOUTH, console, false));
            check(t.pilot.containerMenu instanceof VehicleMenu vm && vm.garage(), "garage screen opens for the parked rover");
            check(clickInto(t.pilot, 0, takeAll(t.pilot, ModItems.ROVER_CARGO_RACK)).isEmpty(), "cargo rack installed");
            check(clickInto(t.pilot, 1, takeAll(t.pilot, ModItems.TORQUE_MOTORS)).isEmpty(), "torque motors installed");
            check(rover.has(VehicleUpgrade.ROVER_CARGO_RACK) && rover.cargoSlots() == 27 && rover.has(VehicleUpgrade.TORQUE_MOTORS), "upgrades active");
            rover.cargo().setItem(20, new ItemStack(ModItems.RAW_HEMATITE, 9));
            t.pilot.closeContainer();
        });

        t.run("!exosuit: assembled, piloted, mines with the drill into its storage", () -> {
            ServerLevel m = mars();
            make("strider_exosuit_kit", 1);
            make("drill_arm", 1);
            BlockPos at = base.offset(6, 0, -10);
            t.moveTo(t.pilot, m, at.getX() + 0.5, surface(m, at.getX(), at.getZ()).getY(), at.getZ() + 3.5, 180);
            check(useOn(t.pilot, ModItems.STRIDER_EXOSUIT_KIT, surface(m, at.getX(), at.getZ()).below(), Direction.UP).consumesAction(), "exosuit assembled");
            exo = m.getEntitiesOfClass(ExosuitEntity.class, new AABB(at).inflate(6)).stream().findFirst().orElseThrow();
            exo.upgrades().setItem(0, takeAll(t.pilot, ModItems.DRILL_ARM));
            t.note("harness: drill arm put straight into the exosuit's upgrade slot (the garage screen path is tested with the rover)");
            hold(t.pilot, ModItems.HIGH_CAPACITY_OXYGEN_TANK);
            check(exo.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && exo.oxygen() > 0, "a tank poured into the pod: " + exo.oxygen() + " O2");
            emptyHand();
            check(exo.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction() && t.pilot.getVehicle() == exo, "piloting the exosuit");
        });
        t.await("  ... mining bonuses apply while seated", () -> t.pilot.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) > 5, 40, () -> {
            check(Breathing.air(t.pilot) == Breathing.Air.VEHICLE, "sealed pod");
            ServerLevel m = mars();
            BlockPos rock = exo.blockPosition().offset(2, -1, 0);
            m.setBlock(rock, ModBlocks.HEMATITE_ORE.defaultBlockState(), 3);
            hold(t.pilot, Items.IRON_PICKAXE);
            int before = exo.energy();
            check(t.pilot.gameMode.destroyBlock(rock), "mined from the exosuit");
            t.note("block break speed " + t.pilot.getAttributeValue(Attributes.BLOCK_BREAK_SPEED) + ", reach " + t.pilot.getAttributeValue(Attributes.BLOCK_INTERACTION_RANGE));
            t.waited = 0;
            final int b = before;
            t.note("drill power " + (b - exo.energy()) + " E");
        });
        t.await("  ... the ore went into the exosuit's storage", () -> exo.cargo().countItem(ModItems.RAW_HEMATITE) > 0, 20, () -> t.pilot.stopRiding());

        t.run("!dust storm: warning, then low solar output; inside the habitat you are safe", () -> {
            ServerLevel m = mars();
            BlockPos panel = base.offset(-5, 0, -6);
            var sp = (SolarPanelBlockEntity) m.getBlockEntity(surface(m, panel.getX(), panel.getZ()).below());
            check(sp != null, "a solar panel at the base");
            MarsWeather w = MarsWeather.get(m);
            w.enter(m, MarsWeather.Phase.WARNING);
            check(w.phase() == MarsWeather.Phase.WARNING, "warning first");
            w.enter(m, MarsWeather.Phase.STORM);
        });
        t.await("  ... storm at full strength", () -> MarsWeather.intensity(mars()) >= 0.99f, 900, () -> {
            check(MarsWeather.solarFactor(mars()) < 0.25, "solar output cut by the dust: x" + MarsWeather.solarFactor(mars()));
            BlockPos inside = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            t.moveTo(t.pilot, mars(), inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, 0);
            check(Breathing.air(t.pilot) == Breathing.Air.HABITAT, "the habitat shelters you");
            MarsWeather.get(mars()).enter(mars(), MarsWeather.Phase.CLEARING);
            MarsWeather.get(mars()).enter(mars(), MarsWeather.Phase.CALM);
            check(MarsWeather.get(mars()).storms() >= 1, "storm counted");
        });

        t.run("survey beacon on the compass, emergency shelter outside", () -> {
            ServerLevel m = mars();
            beaconPos = surface(m, base.getX() + 8, base.getZ() + 8);
            t.moveTo(t.pilot, m, beaconPos.getX() + 0.5, beaconPos.getY(), beaconPos.getZ() + 2.5, 180);
            placeOn(t.pilot, ModItems.SURVEY_BEACON, beaconPos.below(), ModBlocks.SURVEY_BEACON);
            SurveyBeaconBlockEntity.edit(t.pilot, beaconPos, "Ice field", 2);
            CompoundTag pts = Waypoints.collect(t.pilot);
            boolean listed = pts.getList("points", Tag.TAG_COMPOUND).stream().anyMatch(x -> ((CompoundTag) x).getString("n").equals("Ice field"));
            check(listed, "beacon on the compass/map list");
            boolean vehicles = pts.getList("points", Tag.TAG_COMPOUND).stream().anyMatch(x -> ((CompoundTag) x).getInt("k") == Waypoints.Kind.HABITAT.ordinal());
            check(vehicles, "the habitat is listed too");
            // shelter
            BlockPos spot = surface(m, base.getX() - 10, base.getZ() + 10);
            for (int x = -2; x <= 2; x++) for (int y = 0; y <= 4; y++) for (int z = -2; z <= 2; z++)
                m.setBlock(spot.offset(x, y, z), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            t.moveTo(t.pilot, m, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0);
            ItemStack pack = new ItemStack(ModItems.EMERGENCY_SHELTER_PACK);
            com.starhaven.explore.ShelterPackItem.setOxygen(pack, com.starhaven.explore.ShelterPackItem.capacity());
            t.pilot.setItemInHand(InteractionHand.MAIN_HAND, pack);
            pack.use(m, t.pilot, InteractionHand.MAIN_HAND);
            check(Breathing.air(t.pilot) == Breathing.Air.SHELTER, "shelter air");
            var core = (ShelterCoreBlockEntity) m.getBlockEntity(spot.offset(1, 0, 1));
            core.pack(m, t.pilot);
            check(count(t.pilot, ModItems.EMERGENCY_SHELTER_PACK) == 1 && Breathing.air(t.pilot) == Breathing.Air.VACUUM, "packed up again");
        });

        t.run("!pack the rover for transport at the garage; it rides in the Kestrel's hold", () -> {
            ServerLevel m = mars();
            BlockPos console = padPos.offset(0, 0, -3);
            t.moveTo(t.pilot, m, console.getX() + 0.5, console.getY(), console.getZ() + 1.5, 180);
            m.getBlockState(console).useWithoutItem(m, t.pilot, new BlockHitResult(Vec3.atCenterOf(console), Direction.SOUTH, console, false));
            roverEnergyAtPack = rover.energy();
            t.note("before packing: rover cargo " + rover.cargo().countItem(ModItems.RAW_HEMATITE) + " raw hematite, " + rover.energy() + " E, menu " + t.pilot.containerMenu.getClass().getSimpleName());
            check(t.pilot.containerMenu.clickMenuButton(t.pilot, VehicleMenu.BUTTON_PACK), "pack button");
            check(!rover.isAlive() && count(t.pilot, ModItems.PACKED_ROVER) == 1, "the rover is now a crate");
            t.note("crate data: " + hold(t.pilot, ModItems.PACKED_ROVER).getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getList("Cargo", Tag.TAG_COMPOUND));
            check(m.getEntitiesOfClass(RoverEntity.class, new AABB(padPos).inflate(30)).isEmpty(), "no rover left behind");
            t.moveTo(t.pilot, m, kestrel.getX() + 4, kestrel.getY(), kestrel.getZ(), 90);
            emptyHand();
            check(kestrel.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "back in the Kestrel");
            int free = slotOf(ItemStack.EMPTY.getItem());
            check(kestrel.cargo().getItem(free).isEmpty(), "a free cargo slot");
            check(clickInto(t.pilot, 1 + free, takeStack(ModItems.PACKED_ROVER)).isEmpty(), "crate in the hold");
            check(kestrel.cargo().countItem(ModItems.STATION_KIT) == 1, "the station kit is still in the hold");
            t.pilot.closeContainer();
        });

        t.run("!fuel from Mars, then found a station in Mars orbit", () -> {
            int canisters = count(t.pilot, ModItems.FUEL_CANISTER);
            t.note("fuel canisters made on Mars: " + canisters);
            check(canisters >= 1, "Mars-made fuel");
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", kestrel.getId());
            int fuel = kestrel.fuel();
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.station(Planets.MARS_ORBIT).encode());
            check(kestrel.departing(), "launching to found a Mars station (" + fuel + " fuel aboard)");
        });
        t.await("  ... docked at the new station in Mars orbit", () -> t.pilot.level().dimension() == Planets.MARS_ORBIT_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 1200, () -> {
            kestrel = (SkylarkEntity) t.pilot.getVehicle();
            SpaceData data = SpaceData.get(t.server);
            Station ms = data.stations().stream().filter(s -> s.orbit.equals("mars_orbit")).findFirst().orElse(null);
            check(ms != null && kestrel.dockedAt() >= 0, "station founded in Mars orbit, Kestrel docked");
            marsStation = ms.id;
            check(kestrel.cargo().countItem(ModItems.PACKED_ROVER) == 1, "the rover crate made the trip");
        });

        t.run("!unpack the rover on the Mars station deck: same rover, same cargo", () -> {
            ServerLevel mo = t.level(Planets.MARS_ORBIT_KEY);
            t.pilot.stopRiding();
            Station ms = SpaceData.get(t.server).station(marsStation);
            ItemStack crate = kestrel.cargo().removeItem(slotOf(ModItems.PACKED_ROVER), 1);
            BlockPos deck = ms.centre.offset(4, 0, 4);
            t.moveTo(t.pilot, mo, deck.getX() + 0.5, deck.getY() + 1, deck.getZ() + 3.5, 180);
            t.note("crate after the trip: " + crate.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,
                net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getList("Cargo", Tag.TAG_COMPOUND));
            t.pilot.setItemInHand(InteractionHand.MAIN_HAND, crate);
            var r = useOn(t.pilot, ModItems.PACKED_ROVER, deck, Direction.UP);
            check(r.consumesAction(), "unpacked");
            RoverEntity back = mo.getEntitiesOfClass(RoverEntity.class, new AABB(deck).inflate(8)).stream().findFirst().orElseThrow();
            check(back.cargo().countItem(ModItems.RAW_HEMATITE) == 9, "cargo kept: " + back.cargo().countItem(ModItems.RAW_HEMATITE) + " raw hematite");
            check(back.has(VehicleUpgrade.ROVER_CARGO_RACK) && back.has(VehicleUpgrade.TORQUE_MOTORS), "upgrades kept");
            check(back.energy() == roverEnergyAtPack, "battery kept: " + back.energy() + " vs " + roverEnergyAtPack);
            rover = back;
        });

        t.run("!refuel with Mars fuel and fly home to Earth orbit", () -> {
            ServerLevel mo = t.level(Planets.MARS_ORBIT_KEY);
            t.moveTo(t.pilot, mo, kestrel.getX() + 4, kestrel.getY(), kestrel.getZ(), 90);
            emptyHand();
            check(kestrel.interact(t.pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
            int need = kestrel.stats().fuelCost(Planets.MARS_ORBIT, Planets.EARTH_ORBIT);
            int missing = Math.max(0, (need - kestrel.fuel() + 99) / 100);
            int have = count(t.pilot, ModItems.FUEL_CANISTER);
            if (have < missing) {
                give(t.pilot, ModItems.FUEL_CANISTER, missing - have);
                t.note("harness: " + (missing - have) + " more canisters handed over (the processor makes one per 10 s; the test does not wait for them all)");
            }
            check(clickInto(t.pilot, CockpitMenu.FUEL_SLOT, takeAll(t.pilot, ModItems.FUEL_CANISTER)).isEmpty(), "canisters poured");
            CompoundTag ref = new CompoundTag();
            ref.putInt("ship", kestrel.getId());
            int fuel = kestrel.fuel();
            Panels.act(t.pilot, Panels.NAV, ref, "launch", Destination.dock(d2, Planets.EARTH_ORBIT).encode());
            check(kestrel.departing() && fuel - kestrel.fuel() == need, "Mars orbit → Earth orbit: " + need);
        });
        t.await("  ... home at dock 2", () -> t.pilot.level().dimension() == Planets.EARTH_ORBIT_KEY
            && t.pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 1200, () -> {
            kestrel = (SkylarkEntity) t.pilot.getVehicle();
            check(kestrel.dockedAt() == d2.id, "docked at dock 2");
            check(deaths() == deathsAtStart, "the pilot survived the whole expedition (no deaths)");
            t.pilot.stopRiding();
            t.loopComplete = true;
        });
    }

    private static final net.minecraft.server.level.TicketType<net.minecraft.world.level.ChunkPos> TICKET =
        net.minecraft.server.level.TicketType.create("starhaven_selftest", java.util.Comparator.comparingLong(net.minecraft.world.level.ChunkPos::toLong));

    /** Loads chunks around pos in the background (the server keeps ticking; a synchronous load can trip the watchdog). */
    private static void ticket(ServerLevel level, BlockPos pos, int radius) {
        var c = new net.minecraft.world.level.ChunkPos(pos);
        level.getChunkSource().addRegionTicket(TICKET, c, radius, c);
    }

    private static boolean loaded(ServerLevel level, BlockPos pos, int radius) {
        var c = new net.minecraft.world.level.ChunkPos(pos);
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (level.getChunkSource().getChunkNow(c.x + dx, c.z + dz) == null) return false;   // fully loaded only
        }
        return true;
    }

    /** Levels a square (radius r) at pos.y: rock below, air up to h above (a harness shortcut for digging). */
    private static void flatten(ServerLevel m, BlockPos pos, int r, int h) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            for (int dy = 0; dy <= h; dy++) m.setBlock(pos.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
            m.setBlock(pos.offset(dx, -1, dz), ModBlocks.MARS_ROCK.defaultBlockState(), 3);
        }
    }

    private void takeOne(Item item) {
        for (ItemStack st : t.pilot.getInventory().items) if (st.is(item)) { st.shrink(1); return; }
        check(false, "the pilot has a " + item);
    }

    /** Selects an empty hotbar slot (a held oxygen tank would pour into a craft instead of boarding it). */
    private void emptyHand() {
        var inv = t.pilot.getInventory();
        for (int i = 0; i < 9; i++) if (inv.items.get(i).isEmpty()) { inv.selected = i; return; }
        int free = inv.getFreeSlot();
        check(free >= 0, "a free inventory slot");
        inv.items.set(free, inv.items.get(8));
        inv.items.set(8, ItemStack.EMPTY);
        inv.selected = 8;
    }

    /** Takes every stack of an item out of the Kestrel's hold into the pilot's inventory (checked: nothing dropped). */
    private void unload(Item item) {
        int before = count(t.pilot, item), moved = 0;
        for (int i = 0; i < kestrel.cargo().getContainerSize(); i++) {
            ItemStack s = kestrel.cargo().getItem(i);
            if (!s.is(item)) continue;
            moved += s.getCount();
            check(t.pilot.getInventory().add(s.copy()), "room in the inventory for " + item);
            kestrel.cargo().setItem(i, ItemStack.EMPTY);
        }
        check(moved > 0 && count(t.pilot, item) == before + moved, "unloaded " + item + " from the hold");
    }

    /** Removes the first stack of an item from the inventory as it is (components kept, unlike takeAll). */
    private ItemStack takeStack(Item item) {
        var items = t.pilot.getInventory().items;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).is(item)) {
                ItemStack s = items.get(i);
                items.set(i, ItemStack.EMPTY);
                return s;
            }
        }
        throw new AssertionError("player has no " + item);
    }

    private String inv() {
        return t.pilot.getInventory().items.stream().filter(x -> !x.isEmpty())
            .map(x -> x.getCount() + " " + BuiltInRegistries.ITEM.getKey(x.getItem()).getPath()).toList().toString();
    }

    private int freeSlots() {
        int n = 0;
        for (ItemStack s : t.pilot.getInventory().items) if (s.isEmpty()) n++;
        return n;
    }

    private int slotOf(Item item) {
        for (int i = 0; i < kestrel.cargo().getContainerSize(); i++) if (kestrel.cargo().getItem(i).is(item)) return i;
        return -1;
    }

    private void researchStep(Research done, Item next) {
        t.await("research: " + done.title().getString(), () -> Discoveries.knows(t.pilot, done.id()), 600, () -> {
            check(clickInto(t.pilot, 0, takeAll(t.pilot, next)).isEmpty(), "next sample in");
        });
    }

    void writeExpectations() {
        Properties p = new Properties();
        p.setProperty("marsStation", Integer.toString(marsStation));
        p.setProperty("rover", rover.getUUID().toString());
        p.setProperty("roverEnergy", Integer.toString(rover.energy()));
        p.setProperty("exosuit", exo.getUUID().toString());
        p.setProperty("exosuitPos", exo.blockPosition().toShortString());
        p.setProperty("roomMin", room.min.toShortString());
        p.setProperty("beacon", beaconPos.toShortString());
        p.setProperty("extractor", extractorPos.toShortString());
        p.setProperty("garage", padPos.toShortString());
        p.setProperty("storms", Integer.toString(MarsWeather.get(mars()).storms()));
        try (Writer w = Files.newBufferedWriter(EXPECT3)) {
            p.store(w, "Starhaven Stage 3 self-test state at save time");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    // ================================================================== phase 6

    void planPhase6() {
        Properties[] e3 = new Properties[1];
        t.run("!Stage 3 expectations present; the pilot rejoins", () -> {
            e3[0] = load(EXPECT3);
            t.pilot = t.joinPilot(orbit());
            for (Research r : new Research[]{Research.MARTIAN_GEOLOGY, Research.WATER_PROSPECTING, Research.ATMOSPHERIC_CHEMISTRY,
                Research.VEHICLE_LOGISTICS, Research.EXOSUIT_ENGINEERING}) check(Discoveries.knows(t.pilot, r.id()), r.id() + " kept");
        });
        t.run("Mars orbit station kept; the rover is still on its deck (exactly one), battery and cargo kept", () -> {
            Station ms = SpaceData.get(t.server).station(Integer.parseInt(e3[0].getProperty("marsStation")));
            check(ms != null && ms.orbit.equals("mars_orbit"), "Mars station");
            force(t.level(Planets.MARS_ORBIT_KEY), ms.centre, 2, t.forcedOrbit);
        });
        t.await("  ... the rover loads", () -> !t.level(Planets.MARS_ORBIT_KEY).getEntitiesOfClass(RoverEntity.class,
            new AABB(SpaceData.get(t.server).station(Integer.parseInt(e3[0].getProperty("marsStation"))).centre).inflate(30)).isEmpty(), 400, () -> {
            var rovers = t.level(Planets.MARS_ORBIT_KEY).getEntitiesOfClass(RoverEntity.class,
                new AABB(SpaceData.get(t.server).station(Integer.parseInt(e3[0].getProperty("marsStation"))).centre).inflate(30));
            check(rovers.size() == 1, "one rover: " + rovers.size());
            RoverEntity r = rovers.get(0);
            check(r.getUUID().toString().equals(e3[0].getProperty("rover")), "same rover");
            check(r.energy() == Integer.parseInt(e3[0].getProperty("roverEnergy")) && r.cargo().countItem(ModItems.RAW_HEMATITE) == 9
                && r.has(VehicleUpgrade.ROVER_CARGO_RACK), "battery, cargo and upgrades kept");
        });
        t.run("Mars: habitat pressurised, beacon listed, exosuit and storms remembered", () -> {
            ServerLevel m = mars();
            BlockPos roomMin = parse(e3[0].getProperty("roomMin"));
            force(m, roomMin, 2, forcedMars);
            BlockPos exoPos = parse(e3[0].getProperty("exosuitPos"));
            force(m, exoPos, 1, forcedMars);
            check(MarsWeather.get(m).storms() == Integer.parseInt(e3[0].getProperty("storms")), "weather state kept");
        });
        // chunks tick before their entities are loaded (1.21 loads entity sections separately): wait for the exosuit
        t.await("  ... Mars chunks and entities live", () -> mars().isPositionEntityTicking(parse(e3[0].getProperty("exosuitPos")))
            && !mars().getEntitiesOfClass(ExosuitEntity.class, new AABB(parse(e3[0].getProperty("exosuitPos"))).inflate(8)).isEmpty(), 600, () -> {
            ServerLevel m = mars();
            BlockPos roomMin = parse(e3[0].getProperty("roomMin"));
            HabitatModule r = HabitatManager.get(m).moduleAt(roomMin);
            check(r != null && HabitatManager.breathable(HabitatManager.get(m).status(m, r)), "Mars habitat still pressurised");
            var exos = m.getEntitiesOfClass(ExosuitEntity.class, new AABB(parse(e3[0].getProperty("exosuitPos"))).inflate(8));
            check(exos.size() == 1 && exos.get(0).getUUID().toString().equals(e3[0].getProperty("exosuit")), "the exosuit, once");
            check(exos.get(0).cargo().countItem(ModItems.RAW_HEMATITE) > 0 && exos.get(0).has(VehicleUpgrade.DRILL_ARM), "its storage and drill kept");
            t.moveTo(t.pilot, m, roomMin.getX() + 4.5, roomMin.getY() + 1, roomMin.getZ() + 4.5, 0);
            CompoundTag pts = Waypoints.collect(t.pilot);
            check(pts.getList("points", Tag.TAG_COMPOUND).stream().anyMatch(x -> ((CompoundTag) x).getString("n").equals("Ice field")), "beacon kept");
            var ex = (WaterExtractorBlockEntity) m.getBlockEntity(parse(e3[0].getProperty("extractor")));
            check(ex != null, "water extractor kept");
        });
    }

    @SuppressWarnings("unused")
    private static boolean unused(FuelTankBlockEntity f, VehicleEntity v) {
        return f == null && v == null;
    }
}
