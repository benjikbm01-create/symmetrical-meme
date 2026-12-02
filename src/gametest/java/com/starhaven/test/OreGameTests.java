package com.starhaven.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.world.WorldOres;
import com.starhaven.world.WorldOres.Mineral;
import com.starhaven.world.WorldOres.Ore;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Map;

/**
 * The everyday-resource ores of the Starhaven worlds (com.starhaven.world.WorldOres; data from
 * tools/data/vanilla_ores.py): every ore is registered, mined with vanilla's tool tier, drops the vanilla item (its
 * loot table evaluated with and without silk touch, and with fortune), gives vanilla's experience, is in c:ores and
 * the vanilla ore tags, smelts like vanilla's ore blocks; and, per world, the ore feature is listed in every biome of
 * that world, really replaces the world's host stone (and nothing else) when placed in the test level, and its height
 * range overlaps the world's solid terrain (sampled from the real noise settings with a seed). The GameTest server
 * does not load the planet dimensions themselves; the dedicated-server check runOreCheck (OreWorldCheck) generates
 * them for real and counts the ores.
 */
public final class OreGameTests implements FabricGameTest {

    private static final List<String> EXPECTED = List.of(
        "moon_iron_ore", "moon_copper_ore", "mars_copper_ore", "mars_redstone_ore", "mercury_gold_ore", "mercury_iron_ore",
        "venus_gold_ore", "venus_redstone_ore", "asteroid_diamond_ore", "asteroid_gold_ore", "europa_lapis_ore",
        "europa_copper_ore", "titan_coal_ore", "enceladus_emerald_ore", "viridia_coal_ore", "viridia_emerald_ore",
        "neridia_lapis_ore", "neridia_copper_ore", "aetheris_diamond_ore", "vulkar_gold_ore", "vulkar_redstone_ore",
        // Stage 6E: Elysian
        "zephyria_coal_ore", "zephyria_copper_ore", "aurora_emerald_ore", "aurora_lapis_ore", "pelagia_copper_ore",
        "pelagia_gold_ore",
        // Stage 6F: Obsidian
        "ferrus_iron_ore", "ferrus_copper_ore", "ferrus_gold_ore", "tempest_redstone_ore", "tempest_copper_ore",
        "infernum_gold_ore", "infernum_diamond_ore", "infernum_redstone_ore",
        // Stage 6G: Nyx
        "noctis_lapis_ore", "noctis_coal_ore", "glacius_iron_ore", "glacius_emerald_ore", "umbra_diamond_ore", "umbra_redstone_ore");

    /** Every biome of each world (from the world generators). */
    static final Map<String, List<String>> BIOMES = Map.ofEntries(
        Map.entry("moon", List.of("lunar_surface")),
        Map.entry("mars", List.of("mars_plains", "mars_canyons", "mars_highlands", "mars_polar", "mars_volcanic", "mars_dust_basin")),
        Map.entry("mercury", List.of("mercury")),
        Map.entry("venus", List.of("venus_plains", "venus_tessera")),
        Map.entry("asteroid_belt", List.of("asteroid_belt")),
        Map.entry("europa", List.of("europa_surface", "europa_ocean")),
        Map.entry("titan", List.of("titan")),
        Map.entry("enceladus", List.of("enceladus")),
        Map.entry("viridia", List.of("viridia_jungle", "viridia_spore_hollows", "viridia_highlands")),
        Map.entry("neridia", List.of("neridia_isles", "neridia_reefs", "neridia_deep")),
        Map.entry("aetheris", List.of("aetheris_skyreach", "aetheris_crystal_drifts")),
        Map.entry("vulkar", List.of("vulkar_basalt_plains", "vulkar_ash_wastes")),
        Map.entry("zephyria", List.of("zephyria_highmeadows", "zephyria_cascade_vales", "zephyria_cloudveil")),
        Map.entry("aurora", List.of("aurora_glowwood", "aurora_prism_meadows", "aurora_mistvales")),
        Map.entry("pelagia", List.of("pelagia_isles", "pelagia_shallows", "pelagia_deep")),
        // Stage 6F: Obsidian
        Map.entry("ferrus", List.of("ferrus_rust_dunes", "ferrus_iron_mountains", "ferrus_dark_plains")),
        Map.entry("tempest", List.of("tempest_storm_plains", "tempest_highlands", "tempest_valleys")),
        Map.entry("infernum", List.of("infernum_volcanic_peaks", "infernum_fissure_fields", "infernum_ash_basins")),
        // Stage 6G: Nyx
        Map.entry("noctis", List.of("noctis_gloomwood", "noctis_lumen_valley", "noctis_fungal_reach")),
        Map.entry("glacius", List.of("glacius_frozen_plains", "glacius_ice_peaks", "glacius_geothermal_vale")),
        Map.entry("umbra", List.of("umbra_shadow_plains", "umbra_rift_valleys", "umbra_drift_fields")));

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static TagKey<Block> blockTag(String ns, String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(ns, path));
    }

    private static TagKey<Item> itemTag(String ns, String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ns, path));
    }

    // ------------------------------------------------------------------ blocks, tools, tags

    @GameTest(template = EMPTY_STRUCTURE)
    public void worldOresRegisteredWithVanillaTiers(GameTestHelper h) {
        check(WorldOres.ORES.stream().map(Ore::id).toList().equals(EXPECTED), "the world ores in table order: "
            + WorldOres.ORES.stream().map(Ore::id).toList());
        check(BIOMES.keySet().equals(new HashSet<>(WorldOres.ORES.stream().map(Ore::world).toList())), "every world has ores");
        ItemStack wood = new ItemStack(Items.WOODEN_PICKAXE), stone = new ItemStack(Items.STONE_PICKAXE),
            iron = new ItemStack(Items.IRON_PICKAXE), shovel = new ItemStack(Items.DIAMOND_SHOVEL);
        for (Ore ore : WorldOres.ORES) {
            String id = ore.id();
            check(BuiltInRegistries.BLOCK.get(Starhaven.id(id)) == ore.block() && BuiltInRegistries.ITEM.get(Starhaven.id(id)) == ore.item(),
                id + " registered as block and item");
            check(ore.block() instanceof DropExperienceBlock, id + " is a DropExperienceBlock");
            BlockState s = ore.block().defaultBlockState();
            check(s.requiresCorrectToolForDrops(), id + " needs the right tool");
            check(s.is(BlockTags.MINEABLE_WITH_PICKAXE), id + " is mineable with a pickaxe");
            Mineral m = ore.mineral();
            boolean stoneTier = m == Mineral.IRON || m == Mineral.COPPER || m == Mineral.LAPIS;
            check(s.is(BlockTags.NEEDS_IRON_TOOL) == m.needsIron, id + " needs_iron_tool = " + m.needsIron);
            check(s.is(BlockTags.NEEDS_STONE_TOOL) == stoneTier, id + " needs_stone_tool = " + stoneTier);
            check(iron.isCorrectToolForDrops(s), id + ": an iron pickaxe mines it");
            check(stone.isCorrectToolForDrops(s) == !m.needsIron, id + ": a stone pickaxe " + (m.needsIron ? "does not" : "does"));
            check(wood.isCorrectToolForDrops(s) == (m == Mineral.COAL), id + ": a wooden pickaxe only for coal");
            check(!shovel.isCorrectToolForDrops(s), id + ": not a shovel");
            // strength and sound follow the host (ore = host + 1.5, like stone and its ores)
            check(Math.abs(ore.block().defaultDestroyTime() - (ore.host().defaultDestroyTime() + 1.5f)) < 1e-4,
                id + " hardness " + ore.block().defaultDestroyTime() + " = host " + ore.host().defaultDestroyTime() + " + 1.5");
            check(s.getSoundType() == ore.host().defaultBlockState().getSoundType(), id + " sounds like its host");
            // tags: c:ores, c:ores/<mineral>, minecraft:<mineral>_ores, for blocks and items
            String mn = m.id();
            check(s.is(blockTag("c", "ores")) && s.is(blockTag("c", "ores/" + mn)) && s.is(blockTag("minecraft", mn + "_ores")),
                id + " in the block tags c:ores, c:ores/" + mn + ", minecraft:" + mn + "_ores");
            ItemStack stack = new ItemStack(ore.item());
            check(stack.is(itemTag("c", "ores")) && stack.is(itemTag("c", "ores/" + mn)) && stack.is(itemTag("minecraft", mn + "_ores")),
                id + " in the item tags");
            // vanilla experience
            IntProvider xp = xpOf((DropExperienceBlock) ore.block());
            check(xp.getMinValue() == m.xp.getMinValue() && xp.getMaxValue() == m.xp.getMaxValue(),
                id + " experience " + xp.getMinValue() + ".." + xp.getMaxValue());
            // a name and a tooltip
            check(net.minecraft.locale.Language.getInstance().has("block.starhaven." + id), id + " has a name");
        }
        check(Mineral.COAL.xp.getMaxValue() == 2 && Mineral.DIAMOND.xp.getMinValue() == 3 && Mineral.IRON.xp.getMaxValue() == 0,
            "vanilla experience ranges");
        h.succeed();
    }

    private static IntProvider xpOf(DropExperienceBlock block) {
        try {
            var f = DropExperienceBlock.class.getDeclaredField("xpRange");
            f.setAccessible(true);
            return (IntProvider) f.get(block);
        } catch (ReflectiveOperationException e) {
            throw new GameTestAssertException("cannot read the experience of " + block + ": " + e);
        }
    }

    // ------------------------------------------------------------------ loot and smelting

    private static List<ItemStack> drops(ServerLevel level, BlockState s, BlockPos pos, ItemStack tool) {
        return s.getDrops(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(pos))
            .withParameter(LootContextParams.TOOL, tool));
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void worldOresDropTheirVanillaItems(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        BlockPos pos = h.absolutePos(new BlockPos(1, 1, 1));
        var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack plain = new ItemStack(Items.DIAMOND_PICKAXE);
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
        ItemStack fortune = new ItemStack(Items.DIAMOND_PICKAXE);
        fortune.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 3);
        Map<Mineral, int[]> range = Map.of(Mineral.IRON, new int[] {1, 1}, Mineral.COPPER, new int[] {2, 5},
            Mineral.GOLD, new int[] {1, 1}, Mineral.REDSTONE, new int[] {4, 5}, Mineral.LAPIS, new int[] {4, 9},
            Mineral.COAL, new int[] {1, 1}, Mineral.DIAMOND, new int[] {1, 1}, Mineral.EMERALD, new int[] {1, 1});
        var recipes = level.getServer().getRecipeManager();
        for (Ore ore : WorldOres.ORES) {
            BlockState s = ore.block().defaultBlockState();
            int[] r = range.get(ore.mineral());
            int total = 0, rolls = 40;
            for (int i = 0; i < rolls; i++) {
                List<ItemStack> d = drops(level, s, pos, plain);
                check(d.size() == 1 && d.get(0).is(ore.mineral().drop), ore.id() + " drops " + ore.mineral().drop + ": " + d);
                int n = d.get(0).getCount();
                check(n >= r[0] && n <= r[1], ore.id() + " drops " + r[0] + ".." + r[1] + ", got " + n);
                total += n;
            }
            List<ItemStack> ds = drops(level, s, pos, silk);
            check(ds.size() == 1 && ds.get(0).is(ore.item()) && ds.get(0).getCount() == 1, ore.id() + " with silk touch drops itself: " + ds);
            int fortuneTotal = 0;
            for (int i = 0; i < rolls; i++) fortuneTotal += drops(level, s, pos, fortune).stream().mapToInt(ItemStack::getCount).sum();
            check(fortuneTotal > total, ore.id() + " fortune III gives more (" + fortuneTotal + " vs " + total + " in " + rolls + " breaks)");
            // smelting a silk-touched ore block gives what vanilla's ore block gives
            var smelt = recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(ore.item())), level);
            var blast = recipes.getRecipeFor(RecipeType.BLASTING, new SingleRecipeInput(new ItemStack(ore.item())), level);
            Item expected = switch (ore.mineral()) {
                case IRON -> Items.IRON_INGOT; case COPPER -> Items.COPPER_INGOT; case GOLD -> Items.GOLD_INGOT;
                case REDSTONE -> Items.REDSTONE; case LAPIS -> Items.LAPIS_LAZULI; case COAL -> Items.COAL;
                case DIAMOND -> Items.DIAMOND; case EMERALD -> Items.EMERALD;
            };
            check(smelt.isPresent() && smelt.get().value().getResultItem(level.registryAccess()).is(expected), ore.id() + " smelts into " + expected);
            check(blast.isPresent() && blast.get().value().getResultItem(level.registryAccess()).is(expected), ore.id() + " blasts into " + expected);
        }
        // the drops smelt like vanilla's (raw iron -> iron ingot): the ordinary vanilla items, nothing new
        var raw = recipes.getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(Items.RAW_IRON)), level);
        check(raw.isPresent() && raw.get().value().getResultItem(level.registryAccess()).is(Items.IRON_INGOT), "raw iron smelts");
        h.succeed();
    }

    // ------------------------------------------------------------------ world generation, one test per world

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateMoon(GameTestHelper h) { world(h, "moon"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateMars(GameTestHelper h) { world(h, "mars"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateMercury(GameTestHelper h) { world(h, "mercury"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateVenus(GameTestHelper h) { world(h, "venus"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateAsteroidBelt(GameTestHelper h) { world(h, "asteroid_belt"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateEuropa(GameTestHelper h) { world(h, "europa"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateTitan(GameTestHelper h) { world(h, "titan"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateEnceladus(GameTestHelper h) { world(h, "enceladus"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateViridia(GameTestHelper h) { world(h, "viridia"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateNeridia(GameTestHelper h) { world(h, "neridia"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateAetheris(GameTestHelper h) { world(h, "aetheris"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateVulkar(GameTestHelper h) { world(h, "vulkar"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateZephyria(GameTestHelper h) { world(h, "zephyria"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateAurora(GameTestHelper h) { world(h, "aurora"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGeneratePelagia(GameTestHelper h) { world(h, "pelagia"); }
    // Stage 6F: Obsidian
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateFerrus(GameTestHelper h) { world(h, "ferrus"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateTempest(GameTestHelper h) { world(h, "tempest"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateInfernum(GameTestHelper h) { world(h, "infernum"); }
    // Stage 6G: Nyx
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateNoctis(GameTestHelper h) { world(h, "noctis"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateGlacius(GameTestHelper h) { world(h, "glacius"); }
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200) public void oresGenerateUmbra(GameTestHelper h) { world(h, "umbra"); }

    private static void world(GameTestHelper h, String world) {
        ServerLevel level = h.getLevel();
        var access = level.registryAccess();
        var placedReg = access.registryOrThrow(Registries.PLACED_FEATURE);
        var biomeReg = access.registryOrThrow(Registries.BIOME);
        List<Ore> ores = WorldOres.of(world);
        check(!ores.isEmpty() && ores.size() <= (world.equals("infernum") || world.equals("ferrus") ? 3 : 2),
            world + ": one or two ores, three on the industrial worlds Ferrus and Infernum (" + ores.size() + ")");
        DensityFunction fd = density(h, world);
        int step = GenerationStep.Decoration.UNDERGROUND_ORES.ordinal();
        StringBuilder log = new StringBuilder(world + ":");
        for (Ore ore : ores) {
            // 1. listed (in the underground-ores step) by every biome of the world, and by no biome of another world
            Holder<PlacedFeature> placed = placedReg.getHolderOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, Starhaven.id(ore.id())));
            for (String b : BIOMES.get(world)) {
                Biome biome = biomeReg.getOrThrow(ResourceKey.create(Registries.BIOME, Starhaven.id(b)));
                var steps = biome.getGenerationSettings().features();
                check(steps.size() > step && steps.get(step).stream().anyMatch(f -> f.is(placed.unwrapKey().orElseThrow())),
                    ore.id() + " listed by biome " + b);
            }
            biomeReg.holders().filter(b -> b.key().location().getNamespace().equals(Starhaven.MOD_ID))
                .filter(b -> !BIOMES.get(world).contains(b.key().location().getPath()))
                .forEach(b -> check(b.value().getGenerationSettings().features().stream().flatMap(l -> l.stream())
                    .noneMatch(f -> f.is(placed.unwrapKey().orElseThrow())), ore.id() + " only in " + world + ", not in " + b.key().location()));
            // 2. an ore feature that replaces the host with the ore
            ConfiguredFeature<?, ?> cf = placed.value().feature().value();
            check(cf.feature() == Feature.ORE, ore.id() + " is a minecraft:ore feature");
            OreConfiguration oc = (OreConfiguration) cf.config();
            check(oc.targetStates.size() == 1 && oc.targetStates.get(0).state.is(ore.block())
                && oc.targetStates.get(0).target instanceof BlockMatchTest bm && bm.test(ore.host().defaultBlockState(), RandomSource.create())
                && !bm.test(Blocks.STONE.defaultBlockState(), RandomSource.create()), ore.id() + " targets its host " + ore.host());
            // 3. placed for real in the test level: a cube of host stone over a floor of a different rock; the ore
            //    appears in the host and never in the other rock
            int placedBlocks = placeInHost(h, ore, cf, oc.size);
            // 4. its height range overlaps the world's solid terrain (real noise settings, seeded)
            int[] yr = heightRange(access, placed.value(), ore.id());
            int solid = 0, samples = 0;
            for (int i = 0; i < 64; i++) {
                int x = (i % 8) * 37 - 130, z = (i / 8) * 41 - 140;
                for (int y = yr[0]; y <= yr[1]; y += 2) {
                    samples++;
                    if (fd.compute(new DensityFunction.SinglePointContext(x, y, z)) > 0) solid++;
                }
            }
            check(solid > samples / 100, ore.id() + ": solid rock within y " + yr[0] + ".." + yr[1] + " (" + solid + "/" + samples + ")");
            log.append(String.format(" %s [y %d..%d, %d%% solid, %d ore blocks placed in %s]", ore.id(), yr[0], yr[1],
                solid * 100 / samples, placedBlocks, BuiltInRegistries.BLOCK.getKey(ore.host()).getPath()));
        }
        Starhaven.LOG.info("[ore-test] {}", log);
        h.succeed();
    }

    private static int placeInHost(GameTestHelper h, Ore ore, ConfiguredFeature<?, ?> cf, int size) {
        ServerLevel level = h.getLevel();
        BlockState host = ore.host().defaultBlockState();
        for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
            h.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            for (int y = 1; y < 8; y++) h.setBlock(new BlockPos(x, y, z), host);
        }
        int found = 0, attempts = 0;
        RandomSource random = RandomSource.create(ore.id().hashCode());
        while (found == 0 && attempts++ < 20) {
            cf.place(level, level.getChunkSource().getGenerator(), random, h.absolutePos(new BlockPos(4, 3, 4)));
            found = 0;
            for (int x = -1; x < 9; x++) for (int z = -1; z < 9; z++) for (int y = 0; y < 9; y++) {
                BlockState s = h.getBlockState(new BlockPos(x, y, z));
                if (s.is(ore.block())) {
                    check(y >= 1 && y < 8 && x >= 0 && x < 8 && z >= 0 && z < 8, ore.id() + " placed outside the host at " + x + "," + y + "," + z);
                    found++;
                }
            }
        }
        check(found > 0, ore.id() + " never replaced its host in 20 placements");
        check(found <= size * 3, ore.id() + " vein of size " + size + " placed " + found + " blocks");
        return found;
    }

    /** The uniform height range of a placed feature (read from its JSON form). */
    private static int[] heightRange(net.minecraft.core.RegistryAccess access, PlacedFeature pf, String id) {
        JsonElement json = PlacedFeature.DIRECT_CODEC.encodeStart(RegistryOps.create(JsonOps.INSTANCE, access), pf).getOrThrow();
        for (JsonElement e : json.getAsJsonObject().getAsJsonArray("placement")) {
            JsonObject o = e.getAsJsonObject();
            if (o.get("type").getAsString().equals("minecraft:height_range")) {
                JsonObject hgt = o.getAsJsonObject("height");
                return new int[] {hgt.getAsJsonObject("min_inclusive").get("absolute").getAsInt(),
                    hgt.getAsJsonObject("max_inclusive").get("absolute").getAsInt()};
            }
        }
        throw new GameTestAssertException(id + " has no height range");
    }

    private static DensityFunction density(GameTestHelper h, String world) {
        var access = h.getLevel().registryAccess();
        var settings = access.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, Starhaven.id(world)));
        return RandomState.create(settings.value(), access.lookupOrThrow(Registries.NOISE), 987654321L).router().finalDensity();
    }
}
