package com.starhaven.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.destination.MethaneHarvesterBlockEntity;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.halcyon.HalcyonSites;
import com.starhaven.halcyon.HalcyonTerrain;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

import java.io.Reader;
import java.util.List;
import java.util.Set;

/**
 * Stage 5D, the Halcyon system. The GameTest server only has Earth's dimensions, so the worlds are checked the way
 * Stage4WorldGameTests does it: each datapack dimension is decoded against the live registries (type, generator,
 * noise settings, biome source), and its terrain is sampled from the real noise settings with a seed. Machines,
 * crops and the probe wreck are tested for real in the test level.
 */
public final class HalcyonGameTests implements FabricGameTest {

    private static final long SEED = 987654321L;
    private static final List<String> WORLDS = List.of("halcyon_orbit", "viridia", "neridia", "aetheris", "vulkar");

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static DensityFunction density(GameTestHelper h, String world) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Starhaven.id(world)));
        RandomState rs = RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), SEED);
        return rs.router().finalDensity();
    }

    private static int surface(DensityFunction fd, int x, int z) {
        for (int y = 200; y > -60; y--) {
            if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) return y;
        }
        return -64;
    }

    private static double msPerChunk(DensityFunction fd) {
        long t0 = System.nanoTime();
        double sink = 0;
        for (int c = 0; c < 4; c++) for (int bx = 0; bx < 16; bx += 4) for (int bz = 0; bz < 16; bz += 4) for (int y = -60; y < 200; y += 8) {
            sink += fd.compute(new DensityFunction.SinglePointContext(5000 + c * 16 + bx, y, 5000 + bz));
        }
        return (System.nanoTime() - t0) / 1e6 / 4 * (sink == 12345.678 ? 1 : 1);
    }

    /** Decodes data/starhaven/dimension/<world>.json against the server's registries, as a world would load it. */
    private static LevelStem stem(GameTestHelper h, String world) {
        var server = h.getLevel().getServer();
        var res = server.getResourceManager().getResource(Starhaven.id("dimension/" + world + ".json")).orElseThrow(
            () -> new GameTestAssertException("no dimension file for " + world));
        try (Reader r = res.openAsReader()) {
            var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
            return LevelStem.CODEC.parse(ops, JsonParser.parseReader(r)).getOrThrow(e -> new GameTestAssertException(world + ": " + e));
        } catch (java.io.IOException e) {
            throw new GameTestAssertException(world + ": " + e);
        }
    }

    // ------------------------------------------------------------------ the worlds

    @GameTest(template = EMPTY_STRUCTURE)
    public void halcyonWorldsLoadWithTheirEnvironments(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : WORLDS) {
            LevelStem stem = stem(h, world);
            DimensionType type = stem.type().value();
            check(stem.type().is(ResourceKey.create(Registries.DIMENSION_TYPE, Starhaven.id(world))), world + " uses its own dimension type");
            check(type.hasSkyLight() && !type.hasCeiling(), world + " has a sky");
            check(stem.generator() instanceof NoiseBasedChunkGenerator, world + " is a noise world");
            var biomes = stem.generator().getBiomeSource().possibleBiomes();
            check(!biomes.isEmpty() && biomes.stream().allMatch(b -> b.unwrapKey().orElseThrow().location().getNamespace().equals(Starhaven.MOD_ID)),
                world + " uses its own biomes: " + biomes.size());
            report.append(world).append(": ").append(biomes.size()).append(" biomes; ");
            Planet p = Planets.byId(world).orElseThrow();
            check(p.dimension().location().equals(Starhaven.id(world)), world + " planet key");
            check(p.system().equals(Planets.HALCYON), world + " is in the Halcyon system");
            check(Planets.orbitOf(p) == Planets.HALCYON_ORBIT, world + " stages through Halcyon orbit");
        }
        check(stem(h, "vulkar").type().value().ultraWarm(), "Vulkar is ultrawarm");
        // environments
        check(Planets.VIRIDIA.breathable() && Math.abs(Planets.VIRIDIA.gravity() - 0.9) < 1e-9 && Planets.VIRIDIA.hazards().isEmpty(),
            "Viridia: breathable, 0.9 g, no hazards");
        check(!Planets.NERIDIA.breathable() && Math.abs(Planets.NERIDIA.gravity() - 1.1) < 1e-9, "Neridia: CO2 air, 1.1 g");
        check(!Planets.AETHERIS.breathable() && Math.abs(Planets.AETHERIS.gravity() - 0.3) < 1e-9 && Planets.AETHERIS.has(Planet.Hazard.COLD),
            "Aetheris: unbreathable, 0.3 g, cold");
        check(!Planets.VULKAR.breathable() && Planets.VULKAR.has(Planet.Hazard.HEAT), "Vulkar: unbreathable and hot");
        check(Planets.HALCYON_ORBIT.orbit() && Planets.surfaceOf(Planets.HALCYON_ORBIT) == Planets.VIRIDIA, "Halcyon orbit looks down on Viridia");
        check(Planets.interstellar(Planets.EARTH_ORBIT, Planets.VIRIDIA) && !Planets.interstellar(Planets.NERIDIA, Planets.VULKAR),
            "Halcyon is across the interstellar gap; its worlds are one system");
        // wind: Aetheris is the best wind world
        double aetheris = EnvironmentGenerator.windDensity(Planets.AETHERIS_KEY);
        for (var k : List.of(Planets.TITAN_KEY, Planets.VENUS_KEY, Planets.MARS_KEY, net.minecraft.world.level.Level.OVERWORLD)) {
            check(aetheris > EnvironmentGenerator.windDensity(k), "Aetheris' wind beats " + k.location());
        }
        Starhaven.LOG.info("[gametest] Halcyon dimensions: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void halcyonSurfacesHaveSaneHeights(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : new String[]{"viridia", "neridia", "vulkar"}) {
            DensityFunction fd = density(h, world);
            int sea = switch (world) { case "viridia" -> HalcyonTerrain.VIRIDIA_SEA; case "neridia" -> HalcyonTerrain.NERIDIA_SEA; default -> HalcyonTerrain.VULKAR_LAVA; };
            int n = 0, below = 0, deep = 0;
            java.util.List<Integer> ys = new java.util.ArrayList<>();
            for (int gx = -6; gx < 6; gx++) {
                for (int gz = -6; gz < 6; gz++) {
                    int y = surface(fd, gx * 97 + 11, gz * 89 + 5);
                    ys.add(y);
                    if (y < sea) below++;
                    if (y < 10) deep++;
                    n++;
                }
            }
            java.util.Collections.sort(ys);
            int lo = ys.get(n / 20), hi = ys.get(n - 1 - n / 20);
            double ms = msPerChunk(fd);
            int origin = surface(fd, 0, 0);
            report.append(String.format("%s %d..%d below-sea=%d/%d deep=%d origin=%d %.2fms; ", world, lo, hi, below, n, deep, origin, ms));
            check(hi < 200 && hi - lo >= 10, world + " varied surface within the world: " + lo + ".." + hi);
            check(ms < 40, world + " density cost " + ms + " ms per sampled chunk");
            check(origin >= sea, world + ": the origin is dry ground (" + origin + ")");
            switch (world) {
                case "viridia" -> check(below > 0 && below < n * 4 / 10, "Viridia has rivers and seas but is mostly land: " + below + "/" + n);
                case "neridia" -> {
                    check(below > n / 2, "Neridia is mostly ocean: " + below + "/" + n);
                    // trenches are narrow lines: look for them on a fine grid
                    int trench = 0;
                    for (int tx = 0; tx < 40; tx++) for (int tz = 0; tz < 40; tz++) {
                        if (surface(fd, tx * 23 - 460, tz * 23 - 460) < 0) trench++;
                    }
                    report.append("trench columns ").append(trench).append("/1600; ");
                    check(ys.get(0) < 34 && trench > 8 && trench < 400, "Neridia has a deep floor and trenches: lowest "
                        + ys.get(0) + ", trench columns " + trench + "/1600");
                }
                default -> check(below > 0 && below < n / 2, "Vulkar has lava rivers and lakes but is mostly rock: " + below + "/" + n);
            }
        }
        // Neridia: a ship landing anywhere finds an island within 64 blocks (the landing search radius)
        DensityFunction nd = density(h, "neridia");
        int missing = 0;
        for (int i = 0; i < 30; i++) {
            int x = (i * 7919) % 4000 - 2000, z = (i * 104729) % 4000 - 2000;
            if (!landWithin(nd, x, z, HalcyonTerrain.NERIDIA_SEA)) missing++;
        }
        report.append("neridia: no land within 64 for ").append(missing).append("/30 points");
        check(missing == 0, "Neridia: an island within 64 blocks of every landing point (" + missing + " misses)");
        Starhaven.LOG.info("[gametest] Halcyon surfaces: {}", report);
        h.succeed();
    }

    /** Land (a surface above {@code level}) somewhere on the 8-block grid within 64 blocks, like LandingSites. */
    private static boolean landWithin(DensityFunction fd, int x, int z, int level) {
        for (int dx = -64; dx <= 64; dx += 8) {
            for (int dz = -64; dz <= 64; dz += 8) {
                if (fd.compute(new DensityFunction.SinglePointContext(x + dx, level + 1, z + dz)) > 0) return true;
            }
        }
        return false;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
    public void aetherisFloatsOverTheVoid(GameTestHelper h) {
        DensityFunction fd = density(h, "aetheris");
        check(fd.compute(new DensityFunction.SinglePointContext(0, 95, 0)) > 0, "the home island floats at the origin");
        int belowVoid = 0, columns = 0, islandColumns = 0, landingMisses = 0;
        for (int gx = -8; gx < 8; gx++) {
            for (int gz = -8; gz < 8; gz++) {
                int x = gx * 61 + 3, z = gz * 67 + 9;
                columns++;
                for (int y = -60; y < 8; y += 4) if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) belowVoid++;
                int top = surface(fd, x, z);
                if (top > 8) islandColumns++;
            }
        }
        for (int i = 0; i < 30; i++) {
            int x = (i * 7919) % 4000 - 2000, z = (i * 104729) % 4000 - 2000;
            boolean found = false;
            for (int dx = -64; dx <= 64 && !found; dx += 8) for (int dz = -64; dz <= 64 && !found; dz += 8) found = surface(fd, x + dx, z + dz) > 8;
            if (!found) landingMisses++;
        }
        double ms = msPerChunk(fd);
        Starhaven.LOG.info("[gametest] Aetheris: islands over {}/{} columns, solid below y 8: {}, landing misses {}/30, {} ms",
            islandColumns, columns, belowVoid, landingMisses, String.format("%.2f", ms));
        check(belowVoid == 0, "nothing at all below the islands: " + belowVoid);
        check(islandColumns > columns / 10 && islandColumns < columns * 3 / 4, "islands with open sky between: " + islandColumns + "/" + columns);
        check(landingMisses == 0, "an island within 64 blocks of every landing point: " + landingMisses);
        check(ms < 40, "Aetheris density cost " + ms + " ms per sampled chunk");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void halcyonFeatureOrder(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        List<Holder<Biome>> all = new java.util.ArrayList<>();
        biomes.holders().filter(b -> b.key().location().getNamespace().equals(Starhaven.MOD_ID)).forEach(all::add);
        long halcyon = all.stream().filter(b -> Set.of("viridia", "neridia", "aetheris", "vulkar", "halcyon")
            .contains(b.unwrapKey().orElseThrow().location().getPath().split("_")[0])).count();
        check(halcyon == 11, "eleven Halcyon biomes: " + halcyon);
        try {
            net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(all, b -> b.value().getGenerationSettings().features(), true);
        } catch (IllegalStateException e) {
            throw new GameTestAssertException("biome features in conflicting order: " + e.getMessage());
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ resources have uses

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyHalcyonResourceHasAUse(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        java.util.function.Predicate<Item> fabricator = item -> FabricatorRecipes.all().stream()
            .anyMatch(r -> r.parts().stream().anyMatch(p -> p.item() == item));
        java.util.function.Predicate<Item> crafting = item -> recipes.getRecipes().stream()
            .anyMatch(r -> r.value().getIngredients().stream().anyMatch(i -> i.test(new ItemStack(item))));
        for (Item item : List.of(HalcyonItems.ABYSSAL_NODULE, HalcyonItems.AETHER_CRYSTAL, HalcyonItems.RHENIUM_INGOT, HalcyonItems.THREADLEAF_FIBRE)) {
            check(fabricator.test(item), item + " is used by a Fabricator blueprint");
        }
        for (Item item : List.of(HalcyonItems.RAW_RHENIUM, HalcyonItems.SPIRECANE, HalcyonItems.SPOREWOOD, HalcyonItems.THREADLEAF_FIBRE,
                HalcyonItems.NERIDIA_SAND, HalcyonItems.GLOWFROND, HalcyonItems.EMBERBLOOM, HalcyonItems.SKYBELL, HalcyonItems.TIDEFAN)) {
            check(crafting.test(item), item + " is used by a crafting or smelting recipe");
        }
        check(HalcyonItems.SUNPOD.components().has(net.minecraft.core.component.DataComponents.FOOD), "sunpods are food");
        check(new ItemStack(HalcyonItems.HALCYON_PLANKS).is(net.minecraft.tags.ItemTags.PLANKS), "Halcyon planks are planks");
        check(Research.forSample(new ItemStack(HalcyonItems.SURVEY_PROBE_LOG)) == Research.HALCYON_SURVEY, "the probe log starts Halcyon Survey");
        long unlocked = FabricatorRecipes.all().stream().filter(r -> "research_halcyon_survey".equals(r.requiresDiscovery())).count();
        check(unlocked >= 5, "Halcyon Survey unlocks the Halcyon blueprints: " + unlocked);
        FabricatorRecipe tidal = FabricatorRecipes.byId("tidal_generator").orElseThrow();
        check(tidal.result() == HalcyonItems.TIDAL_GENERATOR, "the Tidal Generator has a blueprint");
        h.succeed();
    }

    /** The fuel stop: a Methane Harvester beside Neridia's methane seeps fills a Fuel Canister from grid power. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void neridiaSeepsFuelAMethaneHarvester(GameTestHelper h) {
        BlockPos harvester = new BlockPos(2, 2, 2), battery = new BlockPos(3, 2, 2);
        h.setBlock(harvester.below(), HalcyonBlocks.METHANE_SEEP);
        h.setBlock(harvester.below().west(), HalcyonBlocks.METHANE_SEEP);
        h.setBlock(harvester, ModBlocks.METHANE_HARVESTER);
        h.setBlock(battery, ModBlocks.BATTERY);
        h.runAfterDelay(5, () -> ((BatteryBlockEntity) h.getBlockEntity(battery)).setStored(BatteryBlockEntity.CAPACITY));
        h.runAfterDelay(30, () -> {
            var m = (MethaneHarvesterBlockEntity) h.getBlockEntity(harvester);
            String line = m.statusLine().getString();
            check(line.contains("Pumping") || line.contains("pumping") || line.contains("methane_harvester.working"), "harvesting from the seeps: " + line);
        });
        h.succeedWhen(() -> {
            var m = (MethaneHarvesterBlockEntity) h.getBlockEntity(harvester);
            ItemStack out = m.getItem(0);
            check(out.is(ModItems.FUEL_CANISTER) && out.getCount() >= 1, "a fuel canister from the seeps: " + out);
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void tidalGeneratorNeedsTheSea(GameTestHelper h) {
        check(EnvironmentGenerator.tideStrength(h.getLevel()) > 0, "Earth's Moon raises tides");
        double hi = EnvironmentGenerator.tide(3000), lo = EnvironmentGenerator.tide(9000);
        check(hi > 0.9 && lo < 0.1, "two tides a day: " + hi + " / " + lo);
        BlockPos gen = new BlockPos(3, 2, 3);
        h.setBlock(gen, HalcyonBlocks.TIDAL_GENERATOR);
        h.runAfterDelay(25, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("tidal_dry"), "out of the water: " + g.status());
            // a glass basin full of water around it
            for (int x = 0; x <= 6; x++) for (int y = 0; y <= 4; y++) for (int z = 0; z <= 6; z++) {
                BlockPos p = new BlockPos(x, y + 1, z);
                if (p.equals(gen)) continue;
                boolean wall = x == 0 || x == 6 || z == 0 || z == 6 || y == 0;
                h.setBlock(p, wall ? Blocks.GLASS : y == 4 ? Blocks.AIR : Blocks.WATER);
            }
        });
        h.runAfterDelay(70, () -> {
            var g = (EnvironmentGenerator) h.getBlockEntity(gen);
            check(g.output() > 0 && g.status().startsWith("tidal_"), "in the sea on Earth: " + g.output() + " E/t, " + g.status());
            check(g.output() <= 48 * 0.35 + 1, "Earth's tides are a third of Neridia's: " + g.output());
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ plants

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void alienCropsGrowOnTraysAndSoil(GameTestHelper h) {
        BlockPos tray = new BlockPos(1, 1, 1), soil = new BlockPos(3, 1, 1), cane = new BlockPos(5, 1, 1);
        h.setBlock(tray, ModBlocks.HYDROPONIC_TRAY);
        h.setBlock(soil, HalcyonBlocks.VIRIDIA_SOIL);
        h.setBlock(cane, ModBlocks.HYDROPONIC_TRAY);
        check(HalcyonBlocks.SUNPOD_CROP.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(tray.above())), "sunpods plant on a tray");
        check(HalcyonBlocks.THREADLEAF_CROP.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(soil.above())), "threadleaf plants on Viridia soil");
        check(HalcyonBlocks.SPIRECANE.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(cane.above())), "spirecane plants on a tray");
        check(!HalcyonBlocks.SUNPOD_CROP.defaultBlockState().canSurvive(h.getLevel(), h.absolutePos(new BlockPos(1, 5, 5))), "not in mid-air");
        h.setBlock(tray.above(), HalcyonBlocks.SUNPOD_CROP);
        h.setBlock(cane.above(), HalcyonBlocks.SPIRECANE);
        // Crops grow only with light 9+, read from the light engine, which updates asynchronously: when many tests start
        // at once the freshly placed blocks can still read as dark (seen failing in 1 of 9 runs at the 6J release). Give the
        // light a second to settle before the growth ticks.
        h.runAfterDelay(20, () -> {
            for (int i = 0; i < 300; i++) {   // Stage 7A: 60 left a ~10 % chance of no growth (flaky)
                h.getBlockState(tray).randomTick(h.getLevel(), h.absolutePos(tray), h.getLevel().random);
                h.getBlockState(cane.above()).randomTick(h.getLevel(), h.absolutePos(cane.above()), h.getLevel().random);
            }
            int age = ((CropBlock) HalcyonBlocks.SUNPOD_CROP).getAge(h.getBlockState(tray.above()));
            check(age > 0, "the sunpod grew on the tray: age " + age + ", light " + h.getLevel().getRawBrightness(h.absolutePos(tray.above()), 0));
            check(h.getBlockState(cane.above(2)).is(HalcyonBlocks.SPIRECANE), "spirecane grew a new joint");
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ probe wrecks

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void probeWreckHoldsItsSurveyLog(GameTestHelper h) {
        for (HalcyonSites.World w : HalcyonSites.World.values()) {
            var s = HalcyonSites.siteOf(4242L, w, 0, 0);
            double d = Math.hypot(s.x(), s.z());
            check(d > 60 && d < 300, w + " wreck near the origin but not on it: " + (int) d);
            var far = HalcyonSites.nearest(4242L, w, 2000, -1500);
            check(Math.hypot(far.x() - 2000, far.z() + 1500) < HalcyonSites.cell(w) * 1.5, w + " wreck within a cell or so anywhere");
        }
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), HalcyonBlocks.VULKAR_BASALT);
        BlockPos cache = HalcyonSites.build(h.getLevel(), HalcyonSites.World.VULKAR, h.absolutePos(new BlockPos(4, 2, 4)), Direction.NORTH,
            h.getLevel().random);
        check(h.getLevel().getBlockState(cache).is(Blocks.BARREL), "the sample cache is a barrel at " + cache);
        var container = (RandomizableContainer) h.getLevel().getBlockEntity(cache);
        check(container.getLootTable() != null && container.getLootTable().location().getPath().equals("chests/halcyon_probe_vulkar"),
            "the cache holds the Vulkar probe loot: " + container.getLootTable());
        container.unpackLootTable(null);
        boolean log = false;
        int stacks = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack st = container.getItem(i);
            if (!st.isEmpty()) stacks++;
            if (st.is(HalcyonItems.SURVEY_PROBE_LOG)) log = true;
        }
        check(log && stacks >= 3, "survey log and supplies: " + stacks + " stacks, log " + log);
        check(h.getLevel().getBlockState(cache.above(2)).is(Blocks.LIGHTNING_ROD) || h.getLevel().getBlockState(cache.above()).is(Blocks.IRON_BARS),
            "the probe's antenna mast stands over the cache");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void probeCachesExistForEveryWorld(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (HalcyonSites.World w : HalcyonSites.World.values()) {
            var table = server.reloadableRegistries().getLootTable(HalcyonSites.loot(w));
            check(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "loot table for " + w);
        }
        check(Items.BARREL != null, "barrels");
        h.succeed();
    }
}
