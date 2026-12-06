package com.starhaven.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpawning;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.nyx.DeepCryoPlant;
import com.starhaven.nyx.GravimetricGenerator;
import com.starhaven.nyx.GravityWells;
import com.starhaven.nyx.NyxBlocks;
import com.starhaven.nyx.NyxContent;
import com.starhaven.nyx.NyxItems;
import com.starhaven.nyx.NyxSites;
import com.starhaven.nyx.NyxSpecies;
import com.starhaven.nyx.NyxTerrain;
import com.starhaven.registry.ModItems;
import com.starhaven.science.Research;
import com.starhaven.space.Travel;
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.phys.Vec3;

import java.io.Reader;
import java.util.List;

/**
 * Stage 6G, the Nyx system. As for Halcyon, the GameTest server only has Earth's dimensions: each Nyx dimension is
 * decoded against the live registries and its terrain sampled from the real noise settings with a seed; machines,
 * gravity wells, wildlife habitat rules and the stations are tested for real in the test level. runNyxCheck generates
 * the worlds for real on a dedicated server.
 */
public final class NyxGameTests implements FabricGameTest {

    private static final long SEED = 987654321L;
    private static final List<String> WORLDS = List.of("nyx_orbit", "noctis", "glacius", "umbra");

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
        for (int y = 230; y > -60; y--) {
            if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) return y;
        }
        return -64;
    }

    private static double msPerChunk(DensityFunction fd) {
        long t0 = System.nanoTime();
        double sink = 0;
        for (int c = 0; c < 4; c++) for (int bx = 0; bx < 16; bx += 4) for (int bz = 0; bz < 16; bz += 4) for (int y = -60; y < 200; y += 8) {
            sink += fd.compute(new DensityFunction.SinglePointContext(7000 + c * 16 + bx, y, 7000 + bz));
        }
        return (System.nanoTime() - t0) / 1e6 / 4 * (sink == 12345.678 ? 1 : 1);
    }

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
    public void nyxWorldsLoadWithTheirEnvironments(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : WORLDS) {
            LevelStem stem = stem(h, world);
            DimensionType type = stem.type().value();
            check(stem.type().is(ResourceKey.create(Registries.DIMENSION_TYPE, Starhaven.id(world))), world + " uses its own dimension type");
            check(type.hasSkyLight() && !type.hasCeiling(), world + " has a sky");
            check(stem.generator() instanceof NoiseBasedChunkGenerator, world + " is a noise world");
            var biomes = stem.generator().getBiomeSource().possibleBiomes();
            check(!biomes.isEmpty() && biomes.stream().allMatch(b -> b.unwrapKey().orElseThrow().location().getNamespace().equals(Starhaven.MOD_ID)),
                world + " uses its own biomes");
            check(world.equals("nyx_orbit") ? biomes.size() == 1 : biomes.size() == 3, world + ": " + biomes.size() + " biomes");
            report.append(world).append(": ").append(biomes.size()).append(" biomes; ");
            Planet p = Planets.byId(world).orElseThrow();
            check(p.system().equals("nyx") && Planets.star(p) == Planets.NYX_STAR, world + " belongs to the star Nyx");
            check(Planets.orbitOf(p) == Planets.NYX_ORBIT, world + " stages through Nyx orbit");
        }
        check(stem(h, "noctis").type().value().fixedTime().orElse(-1) == 13300L, "Noctis: eternal dusk (fixed time 13300)");
        check(stem(h, "glacius").type().value().fixedTime().isEmpty(), "Glacius has days and nights");
        check(Planets.surfaceOf(Planets.NYX_ORBIT) == Planets.NOCTIS, "Nyx orbit looks down on Noctis");
        for (Planet p : List.of(Planets.NOCTIS, Planets.GLACIUS, Planets.UMBRA)) check(!p.breathable(), p.id() + " is not breathable");
        check(Planets.GLACIUS.has(Planet.Hazard.COLD) && Planets.NOCTIS.has(Planet.Hazard.DARK) && Planets.UMBRA.has(Planet.Hazard.DARK), "hazards");
        check(Math.abs(Planets.UMBRA.gravity() - 0.55) < 1e-9 && Planets.GLACIUS.gravity() > 1, "Umbra 0.55 g, Glacius heavy");
        // journeys: interstellar from Sol and Halcyon, short hops inside the system, the climb/descent cases
        check(Planets.interstellar(Planets.EARTH_ORBIT, Planets.NOCTIS) && Planets.interstellar(Planets.HALCYON_ORBIT, Planets.UMBRA)
            && !Planets.interstellar(Planets.GLACIUS, Planets.UMBRA), "Nyx is across the interstellar gap; its worlds are one system");
        check(Travel.routeResearch(Planets.EARTH_ORBIT, Planets.NOCTIS).equals(NyxContent.ROUTE)
            && Travel.routeResearch(Planets.UMBRA, Planets.EARTH).equals(NyxContent.ROUTE), "the route to Nyx is research_route_nyx");
        int toGlacius = Planets.fuelCost(Planets.NYX_ORBIT, Planets.GLACIUS), fromGlacius = Planets.fuelCost(Planets.GLACIUS, Planets.NYX_ORBIT);
        int toUmbra = Planets.fuelCost(Planets.NYX_ORBIT, Planets.UMBRA), fromUmbra = Planets.fuelCost(Planets.UMBRA, Planets.NYX_ORBIT);
        check(toGlacius == 160 + 160 && fromGlacius == 460 + 160, "Glacius: descent 160, climb 460 (+160 transfer): " + toGlacius + "/" + fromGlacius);
        check(toUmbra == 160 + 140 && fromUmbra == 160 + 160, "Umbra: descent 140, climb 160: " + toUmbra + "/" + fromUmbra);
        check(Planets.fuelCost(Planets.NYX_ORBIT, Planets.NOCTIS) == 160 + 110 && Planets.fuelCost(Planets.NOCTIS, Planets.NYX_ORBIT) == 340 + 160,
            "Noctis: descent 110, climb 340");
        int ly = (int) Math.round(Planets.lightYears(Planets.EARTH_ORBIT, Planets.NOCTIS));
        check(ly > 100 && ly < 120 && Planets.interstellarTicks(Planets.EARTH_ORBIT, Planets.NOCTIS) > Planets.INTERSTELLAR_TICKS,
            "Nyx ~112 ly: a longer crossing than Halcyon (" + ly + " ly)");
        // power answers: wind on Noctis, none on airless Umbra; geothermal works anywhere with lava (Glacius' vales)
        check(EnvironmentGenerator.windDensity(Planets.NOCTIS_KEY) >= 1.0 && EnvironmentGenerator.windDensity(Planets.UMBRA_KEY) == 0
            && EnvironmentGenerator.windDensity(Planets.GLACIUS_KEY) > 0, "wind: Noctis strong, Glacius thin, Umbra none");
        Starhaven.LOG.info("[gametest] Nyx dimensions: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 800)
    public void nyxSurfacesHaveSaneHeights(GameTestHelper h) {
        StringBuilder report = new StringBuilder();
        for (String world : new String[]{"noctis", "glacius", "umbra"}) {
            DensityFunction fd = density(h, world);
            int n = 0, low = 0, high = 0;
            java.util.List<Integer> ys = new java.util.ArrayList<>();
            for (int gx = -7; gx < 7; gx++) {
                for (int gz = -7; gz < 7; gz++) {
                    int y = surface(fd, gx * 97 + 11, gz * 89 + 5);
                    ys.add(y);
                    if (y < (world.equals("noctis") ? NyxTerrain.NOCTIS_SEA : 50)) low++;
                    if (y > 150) high++;
                    n++;
                }
            }
            java.util.Collections.sort(ys);
            int lo = ys.get(n / 20), hi = ys.get(n - 1 - n / 20);
            int origin = surface(fd, 0, 0), near = surface(fd, 12, -9);
            // caves: air below the surface (at least 8 down) in a sample of columns
            int caveAir = 0, solid = 0;
            for (int i = 0; i < 64; i++) {
                int x = (i % 8) * 23 + 300, z = (i / 8) * 29 + 300;
                int top = surface(fd, x, z);
                for (int y = top - 9; y > top - 60 && y > -50; y -= 2) {
                    if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) solid++;
                    else caveAir++;
                }
            }
            double ms = msPerChunk(fd);
            report.append(String.format("%s %d..%d low=%d high=%d /%d origin=%d caves=%d/%d %.2fms; ", world, lo, hi, low, high, n, origin,
                caveAir, caveAir + solid, ms));
            check(hi - lo >= 12, world + ": varied surface " + lo + ".." + hi);
            check(Math.abs(origin - near) <= 2, world + ": level landing ground at the origin (" + origin + " / " + near + ")");
            check(ms < 40, world + " density cost " + ms + " ms per sampled chunk");
            switch (world) {
                case "noctis" -> {
                    check(origin > NyxTerrain.NOCTIS_SEA + 20, "Noctis: dry ground at the origin: " + origin);
                    check(low > 0 && low < n * 4 / 10, "Noctis: valleys and lakes, mostly land: " + low + "/" + n);
                    check(caveAir > 0, "Noctis has caverns");
                }
                case "glacius" -> {
                    check(high > 0, "Glacius: ice mountains above y 150: " + high + "/" + n + " (max " + ys.get(n - 1) + ")");
                    check(caveAir > 0, "Glacius has ice caves");
                }
                default -> {
                    check(low > 0, "Umbra: rift valleys below y 50: " + low + "/" + n);
                    check(caveAir == 0, "Umbra has no caves: " + caveAir);
                }
            }
        }
        Starhaven.LOG.info("[gametest] Nyx surfaces: {}", report);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void nyxFeatureOrder(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        List<Holder<Biome>> all = new java.util.ArrayList<>();
        biomes.holders().filter(b -> b.key().location().getNamespace().equals(Starhaven.MOD_ID)).forEach(all::add);
        long nyx = all.stream().filter(b -> java.util.Set.of("noctis", "glacius", "umbra", "nyx")
            .contains(b.unwrapKey().orElseThrow().location().getPath().split("_")[0])).count();
        check(nyx == 10, "ten Nyx biomes: " + nyx);
        try {
            net.minecraft.world.level.biome.FeatureSorter.buildFeaturesPerStep(all, b -> b.value().getGenerationSettings().features(), true);
        } catch (IllegalStateException e) {
            throw new GameTestAssertException("biome features in conflicting order: " + e.getMessage());
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ gravity wells

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void gravityWellZoneIsBounded(GameTestHelper h) {
        BlockPos core = new BlockPos(100, 64, -40);
        Vec3 c = Vec3.atBottomCenterOf(core.above());
        check(GravityWells.inZone(core, c) && GravityWells.inZone(core, c.add(0, GravityWells.HEIGHT, 0)), "the column from the core's top up 24");
        check(!GravityWells.inZone(core, c.add(0, GravityWells.HEIGHT + 0.5, 0)), "nothing above the column");
        check(!GravityWells.inZone(core, c.add(0, -0.5, 0)), "nothing below the core's top");
        check(GravityWells.inZone(core, c.add(3.4, 5, 0)) && !GravityWells.inZone(core, c.add(3.6, 5, 0)), "radius 3.5");
        check(GravityWells.inZone(core, c.add(2.4, 10, 2.4)) && !GravityWells.inZone(core, c.add(2.6, 10, 2.6)), "a round column");
        check(GravityWells.active(Planets.UMBRA_KEY) && !GravityWells.active(Level.OVERWORLD) && !GravityWells.active(Planets.GLACIUS_KEY),
            "only Umbra's field makes a core resonate");
        // inert away from Umbra: a core placed here does nothing and is not registered
        h.setBlock(new BlockPos(2, 1, 2), NyxBlocks.GRAVITY_WELL_CORE);
        check(h.getBlockState(new BlockPos(2, 1, 2)).getLightEmission() == 15, "the core glows");
        // the effects themselves: weak gravity (jump boost, slow falling), nothing else
        @SuppressWarnings("removal") ServerPlayer p = h.makeMockServerPlayerInLevel();
        GravityWells.apply(h.getLevel(), p);
        check(p.hasEffect(MobEffects.SLOW_FALLING) && p.hasEffect(MobEffects.JUMP), "slow falling and jump boost inside a well");
        check(p.getEffect(MobEffects.JUMP).getDuration() <= 25, "short effects: gone a second after leaving");
        check(GravimetricGenerator.outputAt(0) == 45 && GravimetricGenerator.outputAt(10) == 35 && GravimetricGenerator.outputAt(40) == 20,
            "gravimetric output 45 at the core, -1 per block, never below 20");
        check(GravityWells.compass(0, -5).equals("n") && GravityWells.compass(5, 0).equals("e") && GravityWells.compass(-3, 3).equals("sw"),
            "gravimeter compass");
        h.runAfterDelay(20, () -> {
            check(GravityWells.wellAt(h.getLevel(), Vec3.atCenterOf(h.absolutePos(new BlockPos(2, 4, 2)))) == null,
                "an Overworld core makes no well");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void gravimetricGeneratorNeedsAWell(GameTestHelper h) {
        BlockPos gen = new BlockPos(3, 2, 3);
        h.setBlock(gen, NyxBlocks.GRAVIMETRIC_GENERATOR);
        h.runAfterDelay(30, () -> {
            var g = (GravimetricGenerator) h.getBlockEntity(gen);
            check(g.output() == 0 && g.status().equals("grav_inert"), "no output off Umbra: " + g.status());
            h.succeed();
        });
    }

    // ------------------------------------------------------------------ the deep cold

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void deepCryoPlantNeedsGlaciusDeepCold(GameTestHelper h) {
        check("wrong_place".equals(DeepCryoPlant.coldProblem(Level.OVERWORLD, 30, 20)), "not on Earth");
        check("wrong_place".equals(DeepCryoPlant.coldProblem(Planets.EUROPA_KEY, 30, 20)), "not on Europa (its cold is shallower)");
        check("wrong_place".equals(DeepCryoPlant.coldProblem(Planets.ENCELADUS_KEY, 30, 20)), "not on Enceladus");
        check("not_deep".equals(DeepCryoPlant.coldProblem(Planets.GLACIUS_KEY, DeepCryoPlant.DEEP_COLD_Y + 1, 20)), "not above y 56");
        check("no_ice".equals(DeepCryoPlant.coldProblem(Planets.GLACIUS_KEY, 40, DeepCryoPlant.ICE_NEEDED - 1)), "needs ice around");
        check(DeepCryoPlant.coldProblem(Planets.GLACIUS_KEY, 40, DeepCryoPlant.ICE_NEEDED) == null, "works deep in Glacius' ice");
        var core = DeepCryoPlant.recipes().get(NyxItems.CRYO_CRYSTAL);
        check(core.in() == 3 && core.out() == NyxItems.CRYOGENIC_CORE, "3 cryo crystals -> a cryogenic core");
        var sc = DeepCryoPlant.recipes().get(ModItems.CONDUCTIVE_ALLOY);
        check(sc.in() == 2 && sc.out() == ModItems.SUPERCONDUCTOR && sc.count() == 2, "2 alloy -> 2 superconductors (the condenser makes 1)");
        // ice around is counted for real; the plant placed here stays idle with the right reason
        BlockPos plant = new BlockPos(3, 3, 3);
        for (int x = 1; x <= 5; x++) for (int z = 1; z <= 5; z++) h.setBlock(new BlockPos(x, 1, z), NyxBlocks.DEEP_ICE);
        h.setBlock(plant, NyxBlocks.DEEP_CRYO_PLANT);
        check(DeepCryoPlant.iceAround(h.getLevel(), h.absolutePos(plant)) == 25, "counts the deep ice 2 blocks below: "
            + DeepCryoPlant.iceAround(h.getLevel(), h.absolutePos(plant)));
        ((DeepCryoPlant) h.getBlockEntity(plant)).setItem(0, new ItemStack(NyxItems.CRYO_CRYSTAL, 3));
        h.runAfterDelay(30, () -> {
            String line = ((DeepCryoPlant) h.getBlockEntity(plant)).statusLine().getString();
            check(line.contains("Too warm") || line.contains("wrong_place"), "idle in the Overworld, and says why: " + line);
            check(((DeepCryoPlant) h.getBlockEntity(plant)).getItem(1).isEmpty(), "made nothing");
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, batch = "nyx_pool")
    public void deepColdLineAndGeothermal(GameTestHelper h) {
        // the freezing rule keys on Glacius, the deep-cold line and an enclosed (sky-less) spot
        ServerLevel l = h.getLevel();
        check(!NyxContent.deepColdAt(l, h.absolutePos(new BlockPos(1, 1, 1))), "never outside Glacius");
        check(NyxContent.COLD_GRACE >= 10 && NyxContent.COLD_PERIOD >= 4, "a grace period, then slow damage");
        // the geothermal pool is sealed and holds lava for a Geothermal Generator
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) for (int y = 0; y < 6; y++) {
            h.setBlock(new BlockPos(x, y, z), y < 5 ? NyxBlocks.GLACIUS_ROCK : Blocks.AIR);
        }
        NyxFeatures_lavaPool(h, new BlockPos(6, 4, 6));
        int lava = 0;
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) for (int y = 0; y < 6; y++) {
            if (h.getBlockState(new BlockPos(x, y, z)).is(Blocks.LAVA)) lava++;
        }
        check(lava >= 12, "a lava pool: " + lava + " lava blocks");
        h.succeed();
    }

    private static void NyxFeatures_lavaPool(GameTestHelper h, BlockPos p) {
        com.starhaven.nyx.NyxFeatures.lavaPool(h.getLevel(), h.absolutePos(p), net.minecraft.util.RandomSource.create(5));
    }

    // ------------------------------------------------------------------ wildlife

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void nyxCreatureSpawnRules(GameTestHelper h) {
        check(NyxSpecies.ALL.size() == 7, "seven Nyx species");
        for (Species sp : NyxSpecies.ALL) {
            check(Creatures.type(sp) != null, sp.id() + " registered");
            check(sp.dimension().location().getNamespace().equals(Starhaven.MOD_ID), sp.id() + " has a world");
            check(sp.densityCap() >= 1 && sp.densityCap() <= 12, sp.id() + " sensible cap " + sp.densityCap());
        }
        long noctis = NyxSpecies.ALL.stream().filter(s -> s.planet().equals("noctis")).count();
        check(noctis == 4, "four Noctis species");
        // Stage 7F: the Gloomstalker hunts in the dark (hostile) and is kept off by light; Duskhorns and Rimebacks fight back
        check(NyxSpecies.GLOOMSTALKER.temperament() == Species.Temperament.HOSTILE && NyxSpecies.GLOOMSTALKER.has(Species.Trait.LIGHT_REPELLED)
            && NyxSpecies.GLOOMSTALKER.attack() > 0 && NyxSpecies.GLOOMSTALKER.signal().id().contains("gloomstalker"),
            "the Gloomstalker hunts in the dark and is kept off by light");
        check(NyxSpecies.ALL.stream().filter(s -> s.temperament() == Species.Temperament.PASSIVE).allMatch(s -> !s.fights()),
            "passive species never fight");
        check(NyxSpecies.DUSKHORN.temperament() == Species.Temperament.NEUTRAL && NyxSpecies.RIMEBACK.temperament() == Species.Temperament.NEUTRAL,
            "the herds defend themselves");
        check(NyxSpecies.NOCTURNE.has(Species.Trait.RARE) && NyxSpecies.NOCTURNE.densityCap() == 1, "the Nocturne is rare");
        check(NyxSpecies.DUSKHORN.has(Species.Trait.NOCTURNAL) && NyxSpecies.DUSKHORN.has(Species.Trait.LIGHT_REPELLED), "nocturnal, light-shy");
        ServerLevel l = h.getLevel();
        // ground: a moss floor; a fern patch; a stone strip
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) h.setBlock(new BlockPos(x, 1, z), x < 5 ? NyxBlocks.NOCTIS_MOSS : NyxBlocks.UMBRA_STONE);
        BlockPos onMoss = h.absolutePos(new BlockPos(2, 2, 3)), onStone = h.absolutePos(new BlockPos(6, 2, 6));
        check(CreatureSpawning.habitatAllows(NyxSpecies.DUSKHORN, l, onMoss), "duskhorns stand on Noctis moss");
        check(!CreatureSpawning.habitatAllows(NyxSpecies.DUSKHORN, l, onStone), "not on Umbra stone");
        check(!CreatureSpawning.habitatAllows(NyxSpecies.LUMENFLY, l, h.absolutePos(new BlockPos(3, 4, 3))), "lumenflies need ferns near");
        h.setBlock(new BlockPos(1, 2, 1), NyxBlocks.DUSKFERN);
        check(CreatureSpawning.habitatAllows(NyxSpecies.LUMENFLY, l, h.absolutePos(new BlockPos(3, 4, 3))), "lumenflies over the ferns");
        check(!CreatureSpawning.habitatAllows(NyxSpecies.LUMENFLY, l, h.absolutePos(new BlockPos(3, 30, 3))), "never high over nothing");
        BlockPos skate = h.absolutePos(new BlockPos(6, 5, 6));
        check(!CreatureSpawning.habitatAllows(NyxSpecies.VOIDSKATE, l, skate), "voidskates need graviton crystals");
        h.setBlock(new BlockPos(7, 2, 7), NyxBlocks.GRAVITON_CRYSTAL);
        check(h.getBlockState(new BlockPos(7, 2, 7)).is(NyxBlocks.GRAVITON_CRYSTAL) && h.getBlockState(new BlockPos(6, 1, 6)).is(NyxBlocks.UMBRA_STONE),
            "the crystal and the stone floor are in place");
        check(CreatureSpawning.habitatAllows(NyxSpecies.VOIDSKATE, l, skate), "voidskates near crystals (floor "
            + CreatureSpawning.probeAir(l, skate, 13, 19) + ")");
        for (Species sp : NyxSpecies.ALL) {
            check(!CreatureSpawning.canSpawn(sp, l, MobSpawnType.NATURAL, onMoss, l.getRandom()), sp.id() + ": only on its own world");
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ stations, science, resources

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100, batch = "nyx_station")
    public void nyxStationsHoldTheirSamples(GameTestHelper h) {
        for (NyxSites.World w : NyxSites.World.values()) {
            var s = NyxSites.siteOf(4242L, w, 0, 0);
            double d = Math.hypot(s.x(), s.z());
            check(d > 60 && d < 300, w + " station near the landing area but not on it: " + (int) d);
            check(h.getLevel().getServer().reloadableRegistries().getLootTable(NyxSites.loot(w))
                != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "loot table for " + w);
        }
        for (int x = 0; x < 12; x++) for (int z = 0; z < 12; z++) h.setBlock(new BlockPos(x, 1, z), NyxBlocks.NOCTIS_MOSS);
        BlockPos cache = NyxSites.build(h.getLevel(), NyxSites.World.NOCTIS, h.absolutePos(new BlockPos(6, 2, 6)), Direction.NORTH, h.getLevel().random);
        check(h.getLevel().getBlockState(cache).is(Blocks.BARREL), "the cache is a barrel");
        var container = (RandomizableContainer) h.getLevel().getBlockEntity(cache);
        check(container.getLootTable() != null && container.getLootTable().location().getPath().equals("chests/nyx_site_noctis"), "Noctis loot");
        container.unpackLootTable(null);
        boolean sample = false;
        int stacks = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack st = container.getItem(i);
            if (!st.isEmpty()) stacks++;
            if (st.is(NyxItems.NOCTIS_SPECIMEN)) sample = true;
        }
        check(sample && stacks >= 3, "specimen and supplies: " + stacks + " stacks");
        int glass = 0;
        for (BlockPos p : BlockPos.betweenClosed(cache.offset(-6, -1, -6), cache.offset(6, 6, 6))) if (h.getLevel().getBlockState(p).is(Blocks.GLASS)) glass++;
        check(glass > 40, "a glass dome around the lab: " + glass + " panes");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyNyxResourceHasAUse(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager();
        java.util.function.Predicate<Item> fabricator = item -> FabricatorRecipes.all().stream()
            .anyMatch(r -> r.parts().stream().anyMatch(p -> p.item() == item));
        java.util.function.Predicate<Item> crafting = item -> recipes.getRecipes().stream()
            .anyMatch(r -> r.value().getIngredients().stream().anyMatch(i -> i.test(new ItemStack(item))));
        for (Item item : List.of(NyxItems.LUMICAP_GEL, NyxItems.PHOTOPHORE_EXTRACT, NyxItems.BIOLENS, NyxItems.CRYO_CRYSTAL,
                NyxItems.CRYOGENIC_CORE, NyxItems.GRAVITON_SHARD, NyxItems.GRAVITON_LATTICE)) {
            check(fabricator.test(item), item + " is used by a Fabricator blueprint");
        }
        for (Item item : List.of(NyxItems.GLIMMERSHROOM, NyxItems.SHADEBLOOM, NyxItems.LUMICAP_GEL, NyxItems.GLOOMWOOD_LOG, NyxItems.DUSKFERN,
                NyxItems.FROSTBLOOM, NyxItems.VOIDBLOOM)) {
            check(crafting.test(item), item + " is used by a crafting recipe");
        }
        check(Research.forSample(new ItemStack(NyxItems.NOCTIS_SPECIMEN)) == Research.NOCTIS_ECOLOGY
            && Research.forSample(new ItemStack(NyxItems.ICE_CORE_SAMPLE)) == Research.GLACIAL_CRYOGEOLOGY
            && Research.forSample(new ItemStack(NyxItems.GRAVIMETRIC_LOG)) == Research.UMBRA_GRAVIMETRY, "the three samples start the research");
        check(Research.NOCTIS_ECOLOGY.id().equals(NyxContent.NOCTIS_ECOLOGY) && Research.UMBRA_GRAVIMETRY.id().equals(NyxContent.UMBRA_GRAVIMETRY)
            && Research.GLACIAL_CRYOGEOLOGY.id().equals(NyxContent.GLACIAL_CRYOGEOLOGY), "research ids");
        for (String r : List.of(NyxContent.NOCTIS_ECOLOGY, NyxContent.GLACIAL_CRYOGEOLOGY, NyxContent.UMBRA_GRAVIMETRY)) {
            long n = FabricatorRecipes.all().stream().filter(x -> r.equals(x.requiresDiscovery())).count();
            check(n >= 4, r + " unlocks blueprints: " + n);
        }
        check(FabricatorRecipes.byId("deep_cryo_plant").orElseThrow().result() == NyxItems.DEEP_CRYO_PLANT, "Deep Cryo Plant blueprint");
        check(new ItemStack(NyxItems.GLOOMWOOD_PLANKS).is(net.minecraft.tags.ItemTags.PLANKS), "gloomwood planks are planks");
        check(NyxBlocks.LUMICAP_LANTERN.defaultBlockState().getLightEmission() == 15 && NyxBlocks.LUMICAP.defaultBlockState().getLightEmission() == 12,
            "the lamp is a full light, lumicaps light Noctis");
        check(NyxContent.DISCOVERIES.size() >= 8 && NyxContent.DISCOVERIES.stream().allMatch(d -> com.starhaven.discovery.Discoveries.byId(d.id()).isPresent()),
            "Nyx scan targets are known to the scanner");
        h.succeed();
    }
}
