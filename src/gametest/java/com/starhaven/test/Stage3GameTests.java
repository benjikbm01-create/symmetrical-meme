package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.explore.ShelterCoreBlockEntity;
import com.starhaven.explore.ShelterPackItem;
import com.starhaven.item.WaterCanisterItem;
import com.starhaven.machine.AtmosphericProcessorBlockEntity;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelCellBlockEntity;
import com.starhaven.machine.WaterExtractorBlockEntity;
import com.starhaven.mars.MarsSites;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Travel;
import com.starhaven.vehicle.PackedVehicleItem;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.VehicleUpgrade;
import com.starhaven.world.MarsTerrain;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;

import java.util.EnumMap;
import java.util.Map;
import java.util.TreeMap;

/** Stage 3 mechanics one at a time. The whole Mars journey runs in WorldSelfTest phases 5 and 6. */
public final class Stage3GameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    /**
     * Mars has six regions in sensible shares, and its land rises and falls (canyons, basins, mountains). Sampled from
     * the real noise settings with a seed (the GameTest server does not load datapack dimensions; the real dimension is
     * exercised by WorldSelfTest phase 5).
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void marsRegionsAndTerrain(GameTestHelper h) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(net.minecraft.core.registries.Registries.NOISE_SETTINGS)
            .getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.NOISE_SETTINGS, Starhaven.id("mars")));
        RandomState rs = RandomState.create(settings.value(), access.lookupOrThrow(net.minecraft.core.registries.Registries.NOISE), 987654321L);
        var router = rs.router();
        var detail = rs.getOrCreateNoise(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.NOISE, Starhaven.id("mars_detail")));
        Map<MarsTerrain.Region, Integer> counts = new EnumMap<>(MarsTerrain.Region.class);
        StringBuilder dump = Boolean.getBoolean("starhaven.dumpMars") || java.nio.file.Files.exists(java.nio.file.Path.of("dump-mars")) ? new StringBuilder() : null;
        int samples = 0;
        double lo = Double.MAX_VALUE, hi = -Double.MAX_VALUE;
        for (int gx = -24; gx < 24; gx++) {
            for (int gz = -24; gz < 24; gz++) {
                int x = gx * 64 + 7, z = gz * 64 + 13;
                var ctx = new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 70, z);
                double c = router.continents().compute(ctx), e = router.erosion().compute(ctx), w = router.ridges().compute(ctx);
                double t = router.temperature().compute(ctx), v = router.vegetation().compute(ctx);
                counts.merge(MarsTerrain.region(c, e, w, t, v), 1, Integer::sum);
                if (dump != null) dump.append(c).append(',').append(e).append(',').append(w).append(',').append(t).append(',').append(v).append('\n');
                double y = MarsTerrain.height(c, e, w, t, v, detail.getValue(x, 0, z), x, z, null);
                lo = Math.min(lo, y);
                hi = Math.max(hi, y);
                samples++;
            }
        }
        Starhaven.LOG.info("[gametest] Mars regions over {} samples: {}; heights {}..{}", samples, counts, (int) lo, (int) hi);
        if (dump != null) {
            try { java.nio.file.Files.writeString(java.nio.file.Path.of("mars_samples.csv"), dump); } catch (java.io.IOException ignored) {}
        }
        check(counts.size() == 6, "all six regions present: " + counts);
        for (var en : counts.entrySet()) {
            check(en.getValue() >= samples / 100, "region " + en.getKey() + " too rare: " + counts);
            check(en.getValue() <= samples * 6 / 10, "region " + en.getKey() + " dominates: " + counts);
        }
        check(hi - lo >= 40, "terrain varies (canyons, basins, mountains): " + (int) lo + ".." + (int) hi);
        check(MarsTerrain.region(0.0, 0.0, 0.0, 0.0, 0.0) == MarsTerrain.Region.CANYONS, "ridges at zero cut a canyon");
        // generation cost: the full terrain density (with its crater, mesa, spire and volcano layers) for 64 chunks of
        // columns; a chunk's column heights should cost a few milliseconds at most
        var fd = router.finalDensity();
        long t0 = System.nanoTime();
        double sink = 0;
        for (int cx = 0; cx < 8; cx++) for (int cz = 0; cz < 8; cz++) for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) {
            sink += fd.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(4000 + cx * 16 + bx, 80, 4000 + cz * 16 + bz));
        }
        double msPerChunk = (System.nanoTime() - t0) / 1e6 / 64;
        Starhaven.LOG.info("[gametest] Mars terrain columns: {} ms per chunk (sink {})", String.format("%.2f", msPerChunk), (int) sink);
        check(msPerChunk < 15, "Mars column heights cost " + msPerChunk + " ms per chunk");
        h.succeed();
    }

    /** Every 2x2 block of 256-block cells holds a survey station, a mining rig, a cargo lander and a habitat or lab. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void marsSitesAlwaysNearby(GameTestHelper h) {
        long seed = 12345L;
        for (int bx = -4; bx < 4; bx++) {
            for (int bz = -4; bz < 4; bz++) {
                EnumMap<MarsSites.Kind, Integer> kinds = new EnumMap<>(MarsSites.Kind.class);
                for (int dx = 0; dx < 2; dx++) for (int dz = 0; dz < 2; dz++) kinds.merge(MarsSites.siteOf(seed, bx * 2 + dx, bz * 2 + dz).kind(), 1, Integer::sum);
                check(kinds.containsKey(MarsSites.Kind.SURVEY) && kinds.containsKey(MarsSites.Kind.MINING) && kinds.containsKey(MarsSites.Kind.CARGO)
                    && (kinds.containsKey(MarsSites.Kind.SHELTER) || kinds.containsKey(MarsSites.Kind.LAB)), "2x2 block " + bx + "," + bz + ": " + kinds);
            }
        }
        check(MarsSites.siteOf(seed, 3, -2).equals(MarsSites.siteOf(seed, 3, -2)), "deterministic");
        h.succeed();
    }

    /**
     * All Mars biomes can share one chunk generator: Minecraft sorts their features into one global order per step and
     * throws "Feature order cycle" on the first Mars chunk if two biomes list the same features in different orders.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void marsBiomeFeatureOrder(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.BIOME);
        java.util.List<Holder<Biome>> mars = new java.util.ArrayList<>();
        biomes.holders().filter(b -> b.key().location().getNamespace().equals(Starhaven.MOD_ID)).forEach(mars::add);
        check(mars.size() >= 7, "Mars biomes registered: " + mars.size());
        try {
            var steps = net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(mars, b -> b.value().getGenerationSettings().features(), true);
            check(!steps.isEmpty(), "feature steps");
        } catch (IllegalStateException e) {
            throw new GameTestAssertException("Mars biome features in conflicting order: " + e.getMessage());
        }
        h.succeed();
    }

    /** Mars needs preparation: research, a ship that can carry the fuel, and a heat shield to land. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void marsTravelRequirements(GameTestHelper h) {
        var server = h.getLevel().getServer();
        SimpleContainer none = new SimpleContainer(3);
        ShipStats skylark = ShipStats.of(ShipClass.SKYLARK, new SimpleContainer(1));
        ShipStats kestrel = ShipStats.of(ShipClass.KESTREL, none);
        SimpleContainer shield = new SimpleContainer(3);
        shield.setItem(0, new ItemStack(ModItems.UPGRADE_HEAT_SHIELD));
        ShipStats shielded = ShipStats.of(ShipClass.KESTREL, shield);
        var skylarkOpts = Travel.options(server, new Travel.Ship(skylark, Planets.EARTH_ORBIT, 1000, 100, false, -1, true));
        var marsForSkylark = skylarkOpts.stream().filter(o -> o.planet().equals("mars_orbit")).findFirst().orElseThrow();
        check(marsForSkylark.problem() != null, "Skylark cannot carry enough for Mars");
        var noResearch = Travel.options(server, new Travel.Ship(shielded, Planets.EARTH_ORBIT, 2400, 100, false, -1, false));
        check(noResearch.stream().filter(o -> o.planet().startsWith("mars")).allMatch(o -> o.problem() != null), "needs Deep-Space Navigation");
        var noShield = Travel.options(server, new Travel.Ship(kestrel, Planets.EARTH_ORBIT, 2400, 100, false, -1, true));
        var surface = noShield.stream().filter(o -> o.planet().equals("mars") && o.kind() == Travel.Kind.SURFACE).findFirst().orElseThrow();
        check(surface.problem() != null, "landing on Mars needs a heat shield");
        var ok = Travel.options(server, new Travel.Ship(shielded, Planets.EARTH_ORBIT, 2400, 100, false, -1, true));
        var go = ok.stream().filter(o -> o.planet().equals("mars") && o.kind() == Travel.Kind.SURFACE).findFirst().orElseThrow();
        check(go.problem() == null && go.fuel() == 2400, "Kestrel with a shield and full tanks can go (cost " + go.fuel() + ")");
        check(Planets.transitTicks(Planets.EARTH_ORBIT, Planets.MARS_ORBIT) > Planets.transitTicks(Planets.EARTH, Planets.MOON), "Mars is a longer journey");
        h.succeed();
    }

    /** A rover charges only from real grid power, holds its cargo and upgrades through saving and packing. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void roverChargingPackingPersistence(GameTestHelper h) {
        BlockPos pad = new BlockPos(1, 1, 1), bat = new BlockPos(0, 1, 1);
        h.setBlock(pad, ModBlocks.VEHICLE_CHARGING_PAD);
        h.setBlock(bat, ModBlocks.BATTERY);
        BatteryBlockEntity battery = (BatteryBlockEntity) h.getBlockEntity(bat);
        battery.setStored(5_000);
        RoverEntity rover = ModEntities.ROVER.create(h.getLevel());
        Vec3 at = h.absoluteVec(Vec3.atBottomCenterOf(pad.above()));
        rover.moveTo(at.x, at.y, at.z, 0, 0);
        rover.setEnergy(0);
        rover.cargo().setItem(5, new ItemStack(Items.DIAMOND, 7));
        rover.upgrades().setItem(0, new ItemStack(ModItems.ROVER_CARGO_RACK));
        h.getLevel().addFreshEntity(rover);
        h.runAfterDelay(60, () -> {
            int got = rover.energy();
            long left = battery.stored();
            check(got > 0, "pad charged the rover: " + got);
            check(got + left <= 5_000, "no free energy: rover " + got + " + battery " + left + " <= 5000");
            check(rover.cargoSlots() == 27 && rover.has(VehicleUpgrade.ROVER_CARGO_RACK), "cargo rack +9: " + rover.cargoSlots());
            // save / load
            CompoundTag tag = new CompoundTag();
            rover.saveWithoutId(tag);
            RoverEntity copy = ModEntities.ROVER.create(h.getLevel());
            copy.load(tag);
            check(copy.energy() == rover.energy() && copy.cargo().getItem(5).getCount() == 7 && copy.has(VehicleUpgrade.ROVER_CARGO_RACK),
                "save/load keeps battery, cargo and upgrades");
            // pack: the crate is the vehicle (the entity is gone)
            ItemStack crate = PackedVehicleItem.pack(rover, ModItems.PACKED_ROVER);
            rover.discard();
            CompoundTag packed = crate.get(DataComponents.CUSTOM_DATA).copyTag();
            RoverEntity unpacked = ModEntities.ROVER.create(h.getLevel());
            unpacked.load(packed);
            check(unpacked.cargo().getItem(5).is(Items.DIAMOND) && unpacked.energy() == got, "crate carries the whole vehicle");
            check(h.getLevel().getEntitiesOfClass(RoverEntity.class, rover.getBoundingBox().inflate(4)).stream().noneMatch(r -> r.isAlive()),
                "packed vehicle left the world (never two)");
            h.succeed();
        });
    }

    /** Water Extractor melts nearby ice on power; a Fuel Cell turns a canister into exactly 6,000 E; the Atmospheric
     *  Processor refuses to work away from Mars and says why. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void waterFuelCellProcessor(GameTestHelper h) {
        h.setBlock(new BlockPos(1, 0, 1), ModBlocks.SUBSURFACE_ICE);
        h.setBlock(new BlockPos(1, 1, 1), ModBlocks.WATER_EXTRACTOR);
        h.setBlock(new BlockPos(0, 1, 1), ModBlocks.BATTERY);
        ((BatteryBlockEntity) h.getBlockEntity(new BlockPos(0, 1, 1))).setStored(30_000);
        h.setBlock(new BlockPos(3, 1, 3), ModBlocks.FUEL_CELL_GENERATOR);
        h.setBlock(new BlockPos(4, 1, 3), ModBlocks.BATTERY);
        FuelCellBlockEntity cell = (FuelCellBlockEntity) h.getBlockEntity(new BlockPos(3, 1, 3));
        cell.setItem(0, new ItemStack(ModItems.FUEL_CANISTER, 1));
        BatteryBlockEntity cellBattery = (BatteryBlockEntity) h.getBlockEntity(new BlockPos(4, 1, 3));
        h.setBlock(new BlockPos(1, 1, 4), ModBlocks.ATMOSPHERIC_PROCESSOR);
        h.setBlock(new BlockPos(0, 1, 4), ModBlocks.BATTERY);
        ((BatteryBlockEntity) h.getBlockEntity(new BlockPos(0, 1, 4))).setStored(30_000);
        AtmosphericProcessorBlockEntity proc = (AtmosphericProcessorBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 4));
        proc.setItem(0, new ItemStack(ModItems.LUNAR_ICE_CRYSTAL, 4));
        h.runAfterDelay(320, () -> {
            WaterExtractorBlockEntity ex = (WaterExtractorBlockEntity) h.getBlockEntity(new BlockPos(1, 1, 1));
            check(ex.water() >= 3, "extractor made water from the ice: " + ex.water());
            // the last tick's 30 E is still in the grid pool when we look (it reaches the battery next tick)
            long e = cellBattery.stored();
            check(e >= 6_000 - FuelCellBlockEntity.OUTPUT && e <= 6_000, "one canister = 6,000 E: " + e);
            check(proc.statusLine().getString().toLowerCase().contains("mars"), "processor explains it needs Mars: " + proc.statusLine().getString());
            check(proc.getItem(1).isEmpty(), "no fuel away from Mars");
            h.succeed();
        });
    }

    /** An emergency shelter inflates around you, holds 5 minutes of air and packs back up with what is left. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void shelterAndTrayWatering(GameTestHelper h) {
        var player = h.makeMockServerPlayerInLevel();
        BlockPos floor = h.absolutePos(new BlockPos(2, 1, 2));
        player.moveTo(Vec3.atBottomCenterOf(floor));
        ItemStack pack = new ItemStack(ModItems.EMERGENCY_SHELTER_PACK);
        ShelterPackItem.setOxygen(pack, 450);
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, pack);
        pack.use(h.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        check(h.getLevel().getBlockState(floor.offset(2, 1, 0)).is(ModBlocks.SHELTER_WALL), "membrane wall");
        check(h.getLevel().getBlockState(floor.offset(0, 4, 0)).is(ModBlocks.SHELTER_WALL), "membrane roof");
        var core = (ShelterCoreBlockEntity) h.getLevel().getBlockEntity(floor.offset(1, 0, 1));
        check(core != null && core.oxygen() == 450, "core holds the pack's oxygen: " + (core == null ? -1 : core.oxygen()));
        check(ShelterCoreBlockEntity.shelters(h.getLevel(), player), "standing inside counts as sheltered");
        core.pack(h.getLevel(), player);
        check(!h.getLevel().getBlockState(floor.offset(2, 1, 0)).is(ModBlocks.SHELTER_WALL), "membrane gone when packed");
        check(player.getInventory().countItem(ModItems.EMERGENCY_SHELTER_PACK) == 1, "pack returned");
        // tray watering
        BlockPos tray = new BlockPos(5, 1, 5);
        h.setBlock(tray, ModBlocks.HYDROPONIC_TRAY);
        ItemStack can = new ItemStack(ModItems.WATER_CANISTER);
        WaterCanisterItem.setWater(can, 4);
        check(HydroponicTrayBlock.water(h.getLevel(), h.absolutePos(tray), h.getBlockState(tray)), "tray accepts water");
        check(h.getBlockState(tray).getValue(HydroponicTrayBlock.WATER) == 3, "tray reservoir full");
        check(!h.getBlockState(new BlockPos(6, 1, 6)).is(Blocks.WATER), "sanity");
        h.succeed();
    }
}
