package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.geology.GeologyFeatures;
import com.starhaven.geology.GeologyTable;
import com.starhaven.geology.OrbitalWreck;
import com.starhaven.infra.Projects;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.planetary.OrbitalCollector;
import com.starhaven.planetary.PlanetaryBlocks;
import com.starhaven.planetary.PlanetaryItems;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.space.Shipyard;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Stage 7C: planetary purposes. The Orbital Collector's catch per orbit, power and open space; the geology table wired
 * into the biomes (and orbits keeping no ore); a mineral chamber keeping every ore vein it meets; and every planetary
 * material of docs/STAGE7_MATERIALS.md having at least two distinct recurring uses (writes material-uses.txt).
 */
public class PlanetaryGameTests implements FabricGameTest {

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void power(GameTestHelper h, BlockPos at) {
        for (int i = 1; i <= 2; i++) {
            h.setBlock(at.east(i), ModBlocks.BATTERY_BANK);
            ((BatteryBlockEntity) h.getBlockEntity(at.east(i))).setStored(100_000);
        }
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 3000)
    public void orbitalCollectorCatchesWhatItsOrbitHolds(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 1, 1);
        BlockPos abs = h.absolutePos(at);
        h.setBlock(at, PlanetaryBlocks.ORBITAL_COLLECTOR);
        OrbitalCollector c = (OrbitalCollector) h.getBlockEntity(at);
        h.runAfterDelay(5, () -> {
            check(c.status().equals("wrong_place"), "the Overworld is no orbit: " + c.status());
            OrbitalCollector.TEST_SITES.put(abs, "mars_orbit");      // stand in for Mars orbit (Phobos dust: coal, 1 min)
        });
        h.runAfterDelay(10, () -> {
            check(c.status().equals("no_power"), "in Mars orbit, unpowered: " + c.status());
            power(h, at);
        });
        h.runAfterDelay(20, () -> check(c.status().equals("working_carbon"), "powered in Mars orbit: " + c.status()));
        h.runAfterDelay(25 + 1200, () -> {
            ItemStack out = c.getItem(0);
            check(out.is(net.minecraft.world.item.Items.COAL) && out.getCount() == 1, "one coal after one minute: " + out);
            OrbitalCollector.TEST_SITES.remove(abs);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyOrbitHasItsOwnCatchAndOrbitsOnly(GameTestHelper h) {
        Set<String> seen = new TreeSet<>();
        for (OrbitalCollector.Catch c : OrbitalCollector.CATCHES) {
            Planet p = Planets.byId(c.place()).orElseThrow(() -> new GameTestAssertException("unknown place " + c.place()));
            check(p.orbit(), c.place() + " is an orbit");
            check(c.item().get() != null && c.item().get() != net.minecraft.world.item.Items.AIR, c.place() + " catches something");
            check(c.ticks() >= 1200, c.place() + ": at most one catch a minute (finite, slow): " + c.ticks());
            check(seen.add(c.place()), c.place() + " listed once");
            check(List.of(OrbitalCollector.STATUSES).contains("working_" + c.kind()), "status for " + c.kind());
        }
        // every staging orbit (the weak ones of PLANETARY_PURPOSES.md) has a catch
        for (String o : List.of("lunar_orbit", "mars_orbit", "halcyon_orbit", "elysian_orbit", "obsidian_orbit", "nyx_orbit")) {
            check(seen.contains(o), o + " has a catch");
        }
        check(OrbitalCollector.catchOf("moon") == null && OrbitalCollector.catchOf("enceladus") == null, "no catch on a surface");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void geologyIsWiredIntoItsBiomesAndOrbitsStayOreFree(GameTestHelper h) {
        var reg = h.getLevel().registryAccess();
        var biomes = reg.registryOrThrow(Registries.BIOME);
        var placed = reg.registryOrThrow(Registries.PLACED_FEATURE);
        check(GeologyTable.ALL.size() >= 25, "the table lists the features: " + GeologyTable.ALL.size());
        for (GeologyTable.Entry e : GeologyTable.ALL) {
            Holder<PlacedFeature> pf = placed.getHolder(net.minecraft.resources.ResourceKey.create(Registries.PLACED_FEATURE, Starhaven.id(e.id())))
                .orElseThrow(() -> new GameTestAssertException("no placed feature " + e.id()));
            check(Planets.byId(e.dimension()).isPresent(), e.id() + ": a real place " + e.dimension());
            for (String b : e.biomes()) {
                Biome biome = biomes.get(Starhaven.id(b));
                check(biome != null, e.id() + ": biome " + b + " exists");
                boolean has = biome.getGenerationSettings().features().get(e.step().ordinal()).contains(pf);
                check(has, e.id() + " is in " + b + " at step " + e.step());
            }
        }
        // the orbits' biomes: no ore feature at all (a wreck's salvage is not a vein)
        for (Planet p : Planets.ALL) {
            if (!p.orbit()) continue;
            for (var entry : biomes.entrySet()) {
                ResourceLocation id = entry.getKey().location();
                if (!id.getNamespace().equals(Starhaven.MOD_ID) || !id.getPath().equals(p.id())) continue;
                for (var step : entry.getValue().getGenerationSettings().features()) {
                    for (Holder<PlacedFeature> f : step) {
                        var type = f.value().feature().value().feature();
                        check(type != net.minecraft.world.level.levelgen.feature.Feature.ORE
                            && type != net.minecraft.world.level.levelgen.feature.Feature.SCATTERED_ORE, p.id() + " has no ore feature");
                    }
                }
            }
        }
        check(!OrbitalWreck.clearOfStations(0, 0) && !OrbitalWreck.clearOfStations(2048 * 3 + 40, -50), "no wreck at a station slot");
        check(OrbitalWreck.clearOfStations(500, 400), "wrecks away from the slots");
        h.succeed();
    }

    /** A chamber carved through rock with an ore vein in it: the vein stays whole, wrapped in rock, nothing floats. */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void chamberKeepsEveryOreVein(GameTestHelper h) {
        var level = h.getLevel();
        // far from every other test (they run side by side): a chunk of its own, high above the terrain
        BlockPos centre = new BlockPos(48_008, 150, 48_008);
        for (int cx = -1; cx <= 1; cx++) for (int cz = -1; cz <= 1; cz++) level.getChunk((48_008 >> 4) + cx, (48_008 >> 4) + cz);
        // a 31×31×24 block of stone with a 2×2×2 iron ore vein in the middle and air above (the "surface")
        for (int x = -15; x <= 15; x++) for (int z = -15; z <= 15; z++) for (int y = -12; y <= 20; y++) {
            level.setBlock(centre.offset(x, y, z), y <= 11 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        List<BlockPos> ores = List.of(centre, centre.east(), centre.above(), centre.east().above(), centre.south(), centre.south().east(),
            centre.south().above(), centre.south().east().above());
        for (BlockPos p : ores) level.setBlock(p, Blocks.IRON_ORE.defaultBlockState(), 2);
        var cfg = new GeologyFeatures.ChamberConfig(List.of(Blocks.STONE), Blocks.SMOOTH_BASALT.defaultBlockState(),
            Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), 6, 6,
            centre.getY(), centre.getY(), 1f, 0f, 0f, 0f);
        var ctx = new net.minecraft.world.level.levelgen.feature.FeaturePlaceContext<>(java.util.Optional.empty(), level,
            level.getChunkSource().getGenerator(), RandomSource.create(7), centre, cfg);
        check(GeologyFeatures.MINERAL_CHAMBER.place(ctx), "the chamber is carved");
        int air = 0;
        for (int x = -10; x <= 10; x++) for (int z = -10; z <= 10; z++) for (int y = -8; y <= 8; y++) {
            if (level.getBlockState(centre.offset(x, y, z)).is(Blocks.CAVE_AIR)) air++;
        }
        check(air > 200, "a real chamber was opened: " + air + " blocks of cave air");
        for (BlockPos p : ores) {
            check(level.getBlockState(p).is(Blocks.IRON_ORE), "the vein is whole at " + p);
            for (var d : net.minecraft.core.Direction.values()) {
                var n = level.getBlockState(p.relative(d));
                check(!n.isAir(), "the vein is wrapped, not floating (" + p.relative(d) + " is " + n + ")");
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ materials

    /** The planetary materials of docs/STAGE7_MATERIALS.md: each must have at least two distinct recurring uses. */
    static final List<String> MATERIALS = List.of("titanium_ingot", "raw_ilmenite", "helium3_cell", "iridium_ingot", "conductive_alloy",
        "superconductor", "photovoltaic_wafer", "impact_glass", "sulfur", "pressure_ceramic", "ceramic_composite", "advanced_polymer",
        "vent_minerals", "plume_crystal", "lunar_ice_crystal", "photonic_crystal", "aether_crystal", "rhenium_ingot", "abyssal_nodule",
        "windglass_shard", "ferrite_ingot", "fulgurite_shard", "storm_cell", "infernite_ingot", "thermal_nozzle", "cryo_crystal",
        "cryogenic_core", "graviton_shard", "graviton_lattice", "lumicap_gel", "photophore_extract", "biolens", "nebular_gas",
        "salvaged_components", "raw_hematite");   // raw ferrite, rhenium, iridium, infernite: smelted into their ingots (listed)

    /** Uses that are machine inputs, not recipes (named by the machine). */
    static final Map<String, List<String>> MACHINE_USES = Map.of(
        "lunar_ice_crystal", List.of("machine:fuel_refinery"),
        "iridium_ingot", List.of("machine:arc_furnace"),
        "impact_glass", List.of("machine:arc_furnace"),
        "conductive_alloy", List.of("machine:cryo_condenser", "machine:deep_cryo_plant"),
        "cryo_crystal", List.of("machine:deep_cryo_plant"),
        "photonic_crystal", List.of("machine:horizon_array"));

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyPlanetaryMaterialHasRecurringUses(GameTestHelper h) {
        Map<String, Set<String>> uses = new LinkedHashMap<>();
        for (String m : MATERIALS) uses.put(m, new TreeSet<>(MACHINE_USES.getOrDefault(m, List.of())));
        Map<Item, String> byItem = new LinkedHashMap<>();
        for (String m : MATERIALS) {
            Item it = BuiltInRegistries.ITEM.get(Starhaven.id(m));
            check(it != net.minecraft.world.item.Items.AIR, "material " + m + " is registered");
            byItem.put(it, m);
        }
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            for (FabricatorRecipe.Part p : r.parts()) {
                if (p.item() != null && byItem.containsKey(p.item())) uses.get(byItem.get(p.item())).add("fab:" + key(r.result()));
            }
        }
        for (RecipeHolder<?> holder : h.getLevel().getServer().getRecipeManager().getRecipes()) {
            ItemStack out = holder.value().getResultItem(h.getLevel().registryAccess());
            if (out.isEmpty()) continue;
            for (Ingredient ing : holder.value().getIngredients()) {
                for (var e : byItem.entrySet()) {
                    if (ing.test(new ItemStack(e.getKey())) && !out.is(e.getKey())) uses.get(e.getValue()).add("recipe:" + key(out.getItem()));
                }
            }
        }
        for (Projects.Project pr : Projects.ALL) {
            for (Projects.Stage st : pr.stages()) for (Shipyard.Part p : st.parts()) {
                if (byItem.containsKey(p.item())) uses.get(byItem.get(p.item())).add("project:" + pr.id());
            }
        }
        for (SurveyTarget t : SurveyTargets.all()) {
            for (SurveyTarget.Part p : t.calibration()) {
                Item it = p.item().get();
                if (byItem.containsKey(it)) uses.get(byItem.get(it)).add("survey:" + t.id());
            }
        }
        List<String> lines = new ArrayList<>();
        List<String> weak = new ArrayList<>();
        for (var e : uses.entrySet()) {
            lines.add(String.format("%-22s %2d  %s", e.getKey(), e.getValue().size(), String.join(", ", e.getValue())));
            if (e.getValue().size() < 2) weak.add(e.getKey() + " " + e.getValue());
        }
        try {
            Files.write(Path.of("material-uses.txt"), lines);
        } catch (Exception ignored) {
        }
        check(weak.isEmpty(), "materials with fewer than two distinct uses: " + weak);
        h.succeed();
    }

    private static String key(Item i) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(i);
        return id.getNamespace().equals(Starhaven.MOD_ID) ? id.getPath() : id.toString();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void plumeClusterBreaksIntoACrystalByHand(GameTestHelper h) {
        BlockPos at = new BlockPos(1, 2, 1);
        h.setBlock(at.below(), ModBlocks.TIGER_STRIPE_ICE);
        h.setBlock(at, PlanetaryBlocks.PLUME_CRYSTAL_CLUSTER);
        var state = h.getBlockState(at);
        var drops = net.minecraft.world.level.block.Block.getDrops(state, h.getLevel(), h.absolutePos(at), null);
        check(drops.size() == 1 && drops.getFirst().is(ModItems.PLUME_CRYSTAL), "a plume crystal by hand: " + drops);
        check(!state.requiresCorrectToolForDrops(), "no tool needed (hand mining stays useful)");
        check(PlanetaryItems.HELIUM3_CELL != null, "helium-3 registered");
        h.succeed();
    }
}
