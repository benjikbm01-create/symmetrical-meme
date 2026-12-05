package com.starhaven.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpawning;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.Species;
import com.starhaven.discovery.Discoveries;
import com.starhaven.elysian.ElysianBlocks;
import com.starhaven.elysian.ElysianCreatures;
import com.starhaven.elysian.ElysianDiscoveries;
import com.starhaven.elysian.ElysianFlora;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.elysian.ElysianRecipes;
import com.starhaven.elysian.ElysianSites;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.industry.EnvironmentGenerator;
import com.starhaven.science.Research;
import com.starhaven.space.Travel;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.storage.loot.LootTable;

import java.io.Reader;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Stage 6E: the Elysian system. Places, routes and dimensions; the three terrain shapes sampled from the real noise
 * settings (shape and cost); the crops' and plants' own rules; the two new environment generators; the wildlife's
 * spawn rules built from blocks; and that every block, item, recipe, research, discovery and site table is complete.
 * The dedicated-server check runElysianCheck (ElysianWorldCheck) generates the worlds for real.
 */
public final class ElysianGameTests implements FabricGameTest {

    private static final List<String> WORLDS = List.of("zephyria", "aurora", "pelagia");
    private static final Map<String, Set<String>> BIOMES = Map.of(
        "zephyria", Set.of("zephyria_highmeadows", "zephyria_cascade_vales", "zephyria_cloudveil"),
        "aurora", Set.of("aurora_glowwood", "aurora_prism_meadows", "aurora_mistvales"),
        "pelagia", Set.of("pelagia_isles", "pelagia_shallows", "pelagia_deep"));

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void fill(ServerLevel l, BlockPos lo, BlockPos hi, BlockState s) {
        for (BlockPos p : BlockPos.betweenClosed(lo, hi)) l.setBlock(p, s, 2);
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

    private static DensityFunction density(GameTestHelper h, String world) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Starhaven.id(world)));
        return RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), 424242L).router().finalDensity();
    }

    private static boolean solid(DensityFunction fd, int x, int y, int z) {
        return fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0;
    }

    // ------------------------------------------------------------------ places

    @GameTest(template = EMPTY_STRUCTURE)
    public void elysianPlacesRoutesAndDimensions(GameTestHelper h) {
        // Stage 6H: the ark Amaranth (a deep-space place) shares the system; the test is about the four Elysian places
        List<Planet> elysian = Planets.inSystem("elysian").stream().filter(p -> !com.starhaven.deepspace.DeepSpacePlaces.isDeepSpace(p)).toList();
        check(elysian.equals(List.of(Planets.ELYSIAN_ORBIT, Planets.ZEPHYRIA, Planets.AURORA, Planets.PELAGIA)), "the four Elysian places: " + elysian);
        for (Planet p : elysian) {
            check(Planets.star(p) == Planets.ELYSIAN_STAR, p.id() + " belongs to the Elysian star");
            check(Planets.orbitOf(p) == Planets.ELYSIAN_ORBIT, p.id() + " stages through Elysian orbit");
            check(Travel.routeResearch(Planets.EARTH_ORBIT, p).equals("research_route_elysian"), p.id() + ": the route research");
            check(Planets.interstellar(Planets.HALCYON_ORBIT, p), p.id() + " is across the gap from Halcyon");
            if (p != Planets.ELYSIAN_ORBIT) check(Planets.fuelCost(Planets.ELYSIAN_ORBIT, p) > 0, p.id() + ": a fuel cost from orbit");
        }
        check(Planets.surfaceOf(Planets.ELYSIAN_ORBIT) == Planets.AURORA, "Elysian orbit looks down on Aurora");
        check(Planets.AURORA.breathable() && !Planets.ZEPHYRIA.breathable() && !Planets.PELAGIA.breathable(), "only Aurora is breathable");
        check(Planets.ZEPHYRIA.gravity() < Planets.AURORA.gravity() && Planets.AURORA.gravity() < Planets.PELAGIA.gravity(), "gravity 0.55 < 0.85 < 0.95");
        int ticks = Planets.interstellarTicks(Planets.EARTH_ORBIT, Planets.ELYSIAN_ORBIT);
        check(ticks > Planets.INTERSTELLAR_TICKS, "Elysian is farther than Halcyon: " + ticks / 1200 + " min");
        StringBuilder sb = new StringBuilder();
        for (String world : WORLDS) {
            LevelStem stem = stem(h, world);
            check(stem.generator() instanceof NoiseBasedChunkGenerator, world + " is a noise world");
            Set<String> biomes = stem.generator().getBiomeSource().possibleBiomes().stream()
                .map(b -> b.unwrapKey().orElseThrow().location().getPath()).collect(Collectors.toSet());
            check(biomes.equals(BIOMES.get(world)), world + " has its three biomes: " + biomes);
            sb.append(world).append(' ').append(biomes.size()).append(" biomes; ");
        }
        check(stem(h, "elysian_orbit").generator().getBiomeSource().possibleBiomes().size() == 1, "the orbit has one biome");
        Starhaven.LOG.info("[gametest] Elysian places: {} crossing {} min, {} fuel", sb, ticks / 1200,
            Planets.interstellarFuel(Planets.EARTH_ORBIT, Planets.ELYSIAN_ORBIT));
        h.succeed();
    }

    // ------------------------------------------------------------------ terrain

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void elysianTerrainShapes(GameTestHelper h) {
        // Zephyria: the origin landmass high up, open air under it, the ground below
        DensityFunction z = density(h, "zephyria");
        check(solid(z, 0, 128, 0), "zephyria: the home landmass at the origin (y 128)");
        check(!solid(z, 0, 86, 0) && !solid(z, 0, 80, 0), "zephyria: open air between the levels under it");
        check(solid(z, 0, 20, 0), "zephyria: the ground level below");
        check(!solid(z, 0, 185, 0), "zephyria: nothing above y 180");
        int airColumnsAbove100 = 0, landmassColumns = 0;
        for (int i = 0; i < 400; i++) {
            int x = (i % 20) * 23 - 230, zz = (i / 20) * 23 - 230;
            boolean any = false;
            for (int y = 100; y <= 175; y += 3) if (solid(z, x, y, zz)) any = true;
            if (any) landmassColumns++; else airColumnsAbove100++;
        }
        check(landmassColumns > 30 && airColumnsAbove100 > 100, "zephyria: landmasses and open sky between them ("
            + landmassColumns + " with land above y 100, " + airColumnsAbove100 + " without)");
        // Aurora: level home ground, hills, vales
        DensityFunction a = density(h, "aurora");
        check(solid(a, 0, 74, 0) && !solid(a, 0, 79, 0), "aurora: level ground at the origin (y 76)");
        int lo = 999, hi = -999;
        for (int i = 0; i < 400; i++) {
            int x = (i % 20) * 31 - 300, zz = (i / 20) * 31 - 300;
            int y = 40;
            while (y < 160 && solid(a, x, y + 1, zz)) y++;
            lo = Math.min(lo, y);
            hi = Math.max(hi, y);
        }
        check(lo < com.starhaven.elysian.ElysianTerrain.AURORA_SEA && hi > 85, "aurora: vales below the water line and hills (" + lo + ".." + hi + ")");
        // Pelagia: an island at the origin, ocean around, deep water far out
        DensityFunction p = density(h, "pelagia");
        check(solid(p, 0, 66, 0), "pelagia: an island at the origin");
        int deep = 0, shallow = 0, land = 0;
        for (int i = 0; i < 400; i++) {
            int x = (i % 20) * 29 - 290, zz = (i / 20) * 29 - 290;
            int y = 0;
            while (y < 160 && solid(p, x, y + 1, zz)) y++;
            if (y >= 64) land++; else if (y >= 50) shallow++; else deep++;
        }
        check(deep > 100 && shallow > 10 && land > 5, "pelagia: deep sea, shallows and islands (" + deep + "/" + shallow + "/" + land + ")");
        // cost: a 16x16 column of 384 blocks
        long t0 = System.nanoTime();
        double sink = 0;
        for (DensityFunction fd : List.of(z, a, p)) {
            for (int bx = 0; bx < 16; bx++) for (int bz = 0; bz < 16; bz++) for (int y = -64; y < 320; y += 2) {
                sink += fd.compute(new DensityFunction.SinglePointContext(7000 + bx, y, 7000 + bz));
            }
        }
        double ms = (System.nanoTime() - t0) / 1e6 / 3;
        check(ms < 400, "terrain cost per chunk (half the blocks) " + ms + " ms");
        Starhaven.LOG.info("[gametest] Elysian terrain: zephyria landmass columns {}/400; aurora surface {}..{}; pelagia deep/shallow/land {}/{}/{}; {} ms per chunk ({})",
            landmassColumns, lo, hi, deep, shallow, land, String.format("%.2f", ms), sink > 0 ? "+" : "-");
        h.succeed();
    }

    // ------------------------------------------------------------------ plants and crops

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void elysianPlantsAndCrops(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(120);
        fill(l, o.offset(-1, -1, -1), o.offset(10, 8, 10), Blocks.AIR.defaultBlockState());
        // seagrape grows under water on a stone floor, without air, to ripe
        fill(l, o, o.offset(4, 0, 4), Blocks.STONE.defaultBlockState());
        fill(l, o.offset(0, 1, 0), o.offset(4, 3, 4), Blocks.WATER.defaultBlockState());
        BlockPos g = o.offset(2, 1, 2);
        l.setBlock(g, ElysianBlocks.SEAGRAPE_CROP.defaultBlockState(), 3);
        for (int i = 0; i < 400 && l.getBlockState(g).getValue(ElysianFlora.WaterCrop.AGE) < 3; i++) {
            l.getBlockState(g).randomTick(l, g, l.getRandom());
        }
        check(l.getBlockState(g).getValue(ElysianFlora.WaterCrop.AGE) == 3, "seagrape ripens under water");
        check(!l.getBlockState(g).getFluidState().isEmpty(), "seagrape keeps its water");
        // brightkelp spreads over the floor, at most four in a patch
        l.setBlock(o.offset(1, 1, 1), ElysianBlocks.BRIGHTKELP.defaultBlockState(), 3);
        for (int i = 0; i < 3000; i++) l.getBlockState(o.offset(1, 1, 1)).randomTick(l, o.offset(1, 1, 1), l.getRandom());
        int kelp = 0;
        for (BlockPos q : BlockPos.betweenClosed(o.offset(0, 1, 0), o.offset(4, 3, 4))) if (l.getBlockState(q).is(ElysianBlocks.BRIGHTKELP)) kelp++;
        check(kelp >= 2 && kelp <= 4, "brightkelp spreads to 2-4 in its patch: " + kelp);
        // gossamer needs the open sky: under a roof its condition fails
        BlockPos c = o.offset(7, 0, 7);
        l.setBlock(c, Blocks.FARMLAND.defaultBlockState(), 3);
        l.setBlock(c.above(), ElysianBlocks.GOSSAMER_CROP.defaultBlockState(), 3);
        l.setBlock(c.above(4), Blocks.STONE.defaultBlockState(), 3);
        ElysianFlora.Crop gossamer = (ElysianFlora.Crop) ElysianBlocks.GOSSAMER_CROP;
        check(gossamer.need() == ElysianFlora.Need.SKY && !gossamer.conditionMet(l, c.above()), "gossamer: no growth under a roof");
        check(((ElysianFlora.Crop) ElysianBlocks.SWEETGLOW_CROP).need() == ElysianFlora.Need.SHADE, "sweetglow ripens in shade");
        check(((ElysianFlora.Crop) ElysianBlocks.VITALIS_CROP).need() == ElysianFlora.Need.NONE, "vitalis needs only air");
        check(ElysianBlocks.VITALIS_CROP.defaultBlockState().canSurvive(l, c.above()), "crops grow on farmland");
        // plants on their soils; glowcaps on any solid floor; the cloud has no shape
        l.setBlock(o.offset(8, 0, 2), ElysianBlocks.AURORA_TURF.defaultBlockState(), 3);
        check(ElysianBlocks.LUMEN_FERN.defaultBlockState().canSurvive(l, o.offset(8, 1, 2)), "lumen fern on aurora turf");
        check(!ElysianBlocks.LUMEN_FERN.defaultBlockState().canSurvive(l, o.offset(8, 2, 2)), "lumen fern not in mid-air");
        check(ElysianBlocks.GLOWCAP.defaultBlockState().canSurvive(l, o.offset(2, 4, 2)) == false, "glowcap needs a floor");
        check(ElysianBlocks.ZEPHYR_CLOUD.defaultBlockState().getCollisionShape(l, o).isEmpty(), "a cloud bank has no collision");
        h.succeed();
    }

    // ------------------------------------------------------------------ generators

    @GameTest(template = EMPTY_STRUCTURE)
    public void elysianEnvironmentGenerators(GameTestHelper h) {
        check(EnvironmentGenerator.thermals(Planets.ZEPHYRIA_KEY) == 1.0, "Zephyria has the strongest thermals");
        check(EnvironmentGenerator.thermals(Planets.ZEPHYRIA_KEY) > 3 * EnvironmentGenerator.thermals(Planets.AURORA_KEY), "elsewhere a fraction");
        check(EnvironmentGenerator.thermals(Planets.MOON_KEY) == 0, "no air, no thermals");
        check(EnvironmentGenerator.swell(Planets.PELAGIA_KEY) == 1.0 && EnvironmentGenerator.swell(Planets.NERIDIA_KEY) == 0.5, "Pelagia has the best swell");
        check(EnvironmentGenerator.swell(Planets.ENCELADUS_KEY) == 0, "no wind, no waves");
        check(EnvironmentGenerator.windDensity(Planets.PELAGIA_KEY) > 0 && EnvironmentGenerator.windDensity(Planets.ZEPHYRIA_KEY) > 0, "Elysian winds");
        // the drop an updraft turbine measures
        ServerLevel l = h.getLevel();
        BlockPos o = h.absolutePos(BlockPos.ZERO).above(150);
        fill(l, o.below(30), o.above(2), Blocks.AIR.defaultBlockState());
        l.setBlock(o.below(21), Blocks.STONE.defaultBlockState(), 3);
        l.setBlock(o, ElysianBlocks.UPDRAFT_TURBINE.defaultBlockState(), 3);
        check(EnvironmentGenerator.dropBelow(l, o) == 20, "a 20-block drop under the turbine: " + EnvironmentGenerator.dropBelow(l, o));
        check(l.getBlockEntity(o) instanceof EnvironmentGenerator e && e.kind() == EnvironmentGenerator.Kind.UPDRAFT, "the turbine is an updraft generator");
        l.setBlock(o.offset(3, 0, 0), ElysianBlocks.WAVE_GENERATOR.defaultBlockState(), 3);
        check(l.getBlockEntity(o.offset(3, 0, 0)) instanceof EnvironmentGenerator e && e.kind() == EnvironmentGenerator.Kind.WAVE,
            "the wave generator is a wave generator");
        h.succeed();
    }

    // ------------------------------------------------------------------ wildlife

    private static boolean allows(Species sp, ServerLevel l, BlockPos p) {
        return CreatureSpawning.habitatAllows(sp, l, p);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void elysianSpawnRules(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockState air = Blocks.AIR.defaultBlockState();
        // registered, scannable, never monsters, listed in their biomes
        for (Species sp : ElysianCreatures.ALL) {
            check(Creatures.type(sp) == ElysianCreatures.TYPES.get(sp), sp.id() + " registered");
            check(sp.category() != MobCategory.MONSTER && sp.category() != MobCategory.MISC, sp.id() + " category " + sp.category());
            check(CreatureSpecies.byId(sp.id()).isPresent(), sp.id() + " known to the PDA");
            check(Discoveries.byId(sp.discoveryId()).isPresent(), sp.id() + " scannable");
            check(net.minecraft.locale.Language.getInstance().has("entity.starhaven." + sp.id()), sp.id() + " named");
            check(BIOMES.get(sp.planet()).containsAll(sp.biomes().stream().map(b -> b.location().getPath()).toList()), sp.id() + " biomes");
        }
        check(ElysianCreatures.THORNMAW.has(Species.Trait.TERRITORIAL) && ElysianCreatures.THORNMAW.attack() > 0
            && ElysianCreatures.ALL.stream().filter(s -> s.attack() > 0).allMatch(s -> s == ElysianCreatures.THORNMAW
                || s.temperament() == Species.Temperament.NEUTRAL),
            "the Thornmaw is the only one that bites unprovoked (Stage 7F: the herds fight back)");
        check(net.minecraft.locale.Language.getInstance().has("message.starhaven.creature.thornmaw_warning"), "the Thornmaw's warning text");
        // Zephyria: turf, flowers, a deep drop
        BlockPos z = h.absolutePos(BlockPos.ZERO).above(130);
        fill(l, z.offset(-1, 0, -1), z.offset(10, 45, 10), air);
        fill(l, z, z.offset(9, 0, 9), ElysianBlocks.ZEPHYR_TURF.defaultBlockState());
        check(allows(ElysianCreatures.PLUMEHORN, l, z.offset(2, 1, 2)), "plumehorn on zephyr turf");
        check(!allows(ElysianCreatures.PLUMEHORN, l, z.offset(2, 4, 2)), "plumehorn: not in mid-air");
        check(!allows(ElysianCreatures.PUFFKIN, l, z.offset(4, 3, 4)), "puffkin needs flowers or cloud near");
        l.setBlock(z.offset(5, 1, 5), ElysianBlocks.SKYBLOSSOM.defaultBlockState(), 3);
        check(allows(ElysianCreatures.PUFFKIN, l, z.offset(4, 3, 4)), "puffkin over the skyblossoms");
        check(!allows(ElysianCreatures.WINDRAY, l, z.offset(4, 3, 4)), "windray: not skimming the turf");
        check(allows(ElysianCreatures.WINDRAY, l, z.offset(4, 20, 4)), "windray high over the ground");
        // Aurora: turf, ferns, night
        BlockPos a = h.absolutePos(BlockPos.ZERO).above(180).offset(14, 0, 0);
        fill(l, a.offset(-1, 0, -1), a.offset(10, 12, 10), air);
        fill(l, a, a.offset(9, 0, 9), ElysianBlocks.AURORA_TURF.defaultBlockState());
        check(allows(ElysianCreatures.SHIMMERHORN, l, a.offset(3, 1, 3)), "shimmerhorn on aurora turf");
        check(allows(ElysianCreatures.THORNMAW, l, a.offset(6, 1, 6)), "thornmaw on aurora turf");
        check(!allows(ElysianCreatures.NIGHTWISP, l, a.offset(3, 3, 3)), "nightwisp needs lumen ferns near");
        l.setBlock(a.offset(4, 1, 4), ElysianBlocks.LUMEN_FERN.defaultBlockState(), 3);
        check(allows(ElysianCreatures.NIGHTWISP, l, a.offset(3, 3, 3)), "nightwisp over the ferns");
        check(CreatureSpawning.timeAllows(ElysianCreatures.NIGHTWISP, l) == !l.isDay(), "nightwisps only at night");
        // Pelagia: a sandy beach beside an open lagoon with reef plants
        BlockPos p = h.absolutePos(BlockPos.ZERO).above(200).offset(0, 0, 14);
        fill(l, p.offset(-1, 0, -1), p.offset(12, 10, 12), Blocks.STONE.defaultBlockState());
        fill(l, p.offset(0, 1, 0), p.offset(11, 10, 11), air);
        fill(l, p.offset(0, 1, 0), p.offset(7, 6, 11), Blocks.WATER.defaultBlockState());     // the lagoon, open to the sky
        fill(l, p.offset(8, 6, 0), p.offset(11, 6, 11), ElysianBlocks.PELAGIA_SAND.defaultBlockState());   // the beach
        check(allows(ElysianCreatures.SHORE_STRIDER, l, p.offset(9, 7, 5)), "shore strider on the beach by the water");
        check(!allows(ElysianCreatures.SHORE_STRIDER, l, p.offset(4, 4, 5)), "shore strider: not in the water");
        check(!allows(ElysianCreatures.SUNSKIPPER, l, p.offset(4, 4, 5)), "sunskipper needs reef plants");
        l.setBlock(p.offset(3, 1, 3), ElysianBlocks.SUNREEF_CORAL.defaultBlockState(), 3);
        check(allows(ElysianCreatures.SUNSKIPPER, l, p.offset(4, 4, 5)), "sunskipper over the reef");
        check(allows(ElysianCreatures.PEARLBACK, l, p.offset(4, 2, 4)), "pearlback grazing the reef floor");
        h.succeed();
    }

    // ------------------------------------------------------------------ content completeness

    @GameTest(template = EMPTY_STRUCTURE)
    public void elysianContentIsComplete(GameTestHelper h) {
        var lang = net.minecraft.locale.Language.getInstance();
        var server = h.getLevel().getServer();
        int blocks = 0;
        for (Item i : ElysianItems_TAB()) {
            var key = BuiltInRegistries.ITEM.getKey(i);
            check(lang.has(i.getDescriptionId()), key + " has a name");
            check(lang.has("tooltip.starhaven." + key.getPath()),
                key + " explains itself");
            if (i instanceof net.minecraft.world.item.BlockItem bi) {
                blocks++;
                check(lang.has(bi.getBlock().getDescriptionId()), key + " block has a name");
                var table = bi.getBlock().getLootTable();
                check(server.reloadableRegistries().getLootTable(table) != LootTable.EMPTY, key + " has a loot table");
            }
        }
        for (ElysianSites.World w : ElysianSites.World.values()) {
            check(server.reloadableRegistries().getLootTable(ElysianSites.loot(w)) != LootTable.EMPTY, "site cache table for " + w);
        }
        for (String r : List.of(ElysianRecipes.AEROLOGY, ElysianRecipes.BIOLOGY, ElysianRecipes.ECOLOGY)) {
            long n = FabricatorRecipes.all().stream().filter(f -> r.equals(f.requiresDiscovery())).count();
            check(n >= 2, r + " unlocks " + n + " blueprints");
            check(lang.has("research.starhaven." + r) && lang.has("research.starhaven." + r + ".unlocks"), r + " text");
        }
        check(Research.ZEPHYRIAN_AEROLOGY.sample() == ElysianItems.AEROSTAT_LOG && Research.AURORA_BIOLOGY.sample() == ElysianItems.BIOSURVEY_SAMPLE
            && Research.PELAGIC_ECOLOGY.sample() == ElysianItems.REEF_SURVEY_CORE, "each world's site gives its research sample");
        for (var d : ElysianDiscoveries.ALL) {
            check(Discoveries.byId(d.id()).isPresent() && lang.has("discovery.starhaven." + d.id() + ".text"), d.id() + " scannable with text");
        }
        check(Discoveries.of(ElysianBlocks.AEROLITH.defaultBlockState()).map(d -> d.id().equals("zephyria_aerolith")).orElse(false), "scanning aerolith");
        for (String adv : List.of("elysian", "zephyria", "aurora", "pelagia", "elysian_glider", "elysian_updraft", "elysian_medicine",
            "elysian_wave", "elysian_survey")) {
            check(server.getAdvancements().get(Starhaven.id(adv)) != null, "advancement " + adv);
        }
        Starhaven.LOG.info("[gametest] Elysian content: {} blocks, {} tab items, 3 research ids, {} discoveries", blocks, ElysianItems_TAB().size(),
            ElysianDiscoveries.ALL.size());
        h.succeed();
    }

    @SuppressWarnings("unchecked")
    private static List<Item> ElysianItems_TAB() {
        try {
            var f = ElysianItems.class.getDeclaredField("TAB");
            f.setAccessible(true);
            return (List<Item>) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("TAB: " + e);
        }
    }
}
