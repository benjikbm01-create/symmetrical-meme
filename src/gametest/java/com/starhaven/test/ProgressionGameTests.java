package com.starhaven.test;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.galaxy.SurveyTarget;
import com.starhaven.galaxy.SurveyTargets;
import com.starhaven.infra.Projects;
import com.starhaven.odyssey.FlagshipYard;
import com.starhaven.science.Research;
import com.starhaven.space.ShipClass;
import com.starhaven.space.Shipyard;
import com.starhaven.space.Travel;
import com.starhaven.space.Upgrade;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stage 6J progression audit (brief §115, §140): every Starhaven item a survival player can hold must be obtainable from
 * a fresh survival start, without circularity, through the Odyssey, the new stars and deep space.
 *
 * <p>The audit runs a fixpoint over <em>rules</em>, each "needs these items / knowledge / places, gives these items /
 * knowledge / places", collected from the real game data wherever it exists:
 * <ul>
 *   <li>vanilla items are the survival start (Earth); a place is reached by the travel rules of {@link Travel#routeProblem}
 *       (mirrored below, each line cites the rule it mirrors);</li>
 *   <li>world blocks per dimension come from the dimension's own generator and biomes, encoded with their codecs (noise
 *       settings, every placed feature, followed through feature references), and their real drops
 *       ({@link Block#getDrops} with an empty hand, diamond tools, shears and Silk Touch, several rolls);</li>
 *   <li>creatures per dimension from the biomes' spawn lists, and their loot tables rolled;</li>
 *   <li>site containers: every chest loot table rolled 200 times, placed at the site's world (table below); data
 *       terminals give their sample (the {@code Sites.loot} switch);</li>
 *   <li>vanilla recipes (crafting, smelting, ...) from the recipe manager; every Fabricator blueprint with its
 *       discovery/research gate; research ({@link Research}: station + samples + prerequisites); scanner discoveries;
 *       shipyard blueprints; the Flagship Yard stages; capstones; observatory surveys; science projects;</li>
 *   <li>machine products (not recipes), each with its machine, inputs and the world it must stand on (table below).</li>
 * </ul>
 * The order items become obtainable is written to {@code progression-report.txt} in the run directory.
 */
public class ProgressionGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    // ------------------------------------------------------------------ the model

    /** One alternative set: any one of these tokens satisfies the need. Tokens: "item:<id>", "know:<id>", "place:<id>". */
    record Need(List<String> anyOf) {
        static Need of(String... t) { return new Need(List.of(t)); }
    }

    record Rule(String source, List<Need> needs, List<String> gives) {}

    private final List<Rule> rules = new ArrayList<>();
    private final Set<String> have = new LinkedHashSet<>();
    private final Map<String, String> firstSource = new HashMap<>();

    private static String item(Item i) { return "item:" + BuiltInRegistries.ITEM.getKey(i); }
    private static String item(String id) {
        ResourceLocation rl = id.contains(":") ? ResourceLocation.parse(id) : Starhaven.id(id);
        check(BuiltInRegistries.ITEM.containsKey(rl), "audit names an unknown item " + rl);
        return "item:" + rl;
    }
    private static String know(String id) { return "know:" + id; }
    private static String place(String id) { return "place:" + id; }

    private void rule(String source, List<Need> needs, String... gives) {
        rules.add(new Rule(source, needs, List.of(gives)));
    }

    private void rule(String source, List<Need> needs, Collection<String> gives) {
        rules.add(new Rule(source, needs, List.copyOf(gives)));
    }

    private static List<Need> all(String... tokens) {
        List<Need> out = new ArrayList<>();
        for (String t : tokens) out.add(Need.of(t));
        return out;
    }

    private static List<Need> plus(List<Need> a, Need... more) {
        List<Need> out = new ArrayList<>(a);
        out.addAll(List.of(more));
        return out;
    }

    // ------------------------------------------------------------------ the test

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void everySurvivalItemIsObtainable(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        ServerLevel level = h.getLevel();
        List<String> report = new ArrayList<>();

        // 0. the survival start: every vanilla item (vanilla survival is assumed to work), standing on Earth
        // (except the vanilla items no survival player can get)
        Set<Item> creativeOnly = Set.of(Items.BEDROCK, Items.COMMAND_BLOCK, Items.CHAIN_COMMAND_BLOCK, Items.REPEATING_COMMAND_BLOCK,
            Items.COMMAND_BLOCK_MINECART, Items.BARRIER, Items.STRUCTURE_BLOCK, Items.STRUCTURE_VOID, Items.JIGSAW, Items.LIGHT,
            Items.DEBUG_STICK, Items.SPAWNER, Items.TRIAL_SPAWNER, Items.VAULT, Items.REINFORCED_DEEPSLATE, Items.BUDDING_AMETHYST,
            Items.PETRIFIED_OAK_SLAB, Items.KNOWLEDGE_BOOK, Items.END_PORTAL_FRAME, Items.FARMLAND, Items.DIRT_PATH,
            Items.INFESTED_STONE, Items.PLAYER_HEAD);
        for (Item i : BuiltInRegistries.ITEM) {
            if (!BuiltInRegistries.ITEM.getKey(i).getNamespace().equals("minecraft") || creativeOnly.contains(i)) continue;
            if (i instanceof net.minecraft.world.item.SpawnEggItem) continue;
            give(item(i), "vanilla survival");
        }
        give(place("earth"), "start");

        travelRules();
        int worldBlocks = worldRules(server, level, report);
        int lootTables = lootRules(server, level);
        int recipes = recipeRules(server);
        fabricatorRules();
        galleyRules();
        knowledgeRules();
        machineRules();

        Set<String> seeds = new LinkedHashSet<>(have);
        // fixpoint, in rounds (the round number is a rough "how far into the game")
        Map<String, Integer> round = new HashMap<>();
        int r = 0;
        boolean changed = true;
        while (changed) {
            changed = false;
            r++;
            List<String> gained = new ArrayList<>();
            for (Rule rule : rules) {
                if (!satisfied(rule)) continue;
                for (String g : rule.gives()) {
                    if (have.add(g)) {
                        firstSource.put(g, rule.source());
                        round.put(g, r);
                        gained.add(g);
                        changed = true;
                    }
                }
            }
            if (!gained.isEmpty()) {
                report.add("== round " + r + ": " + gained.size() + " new");
                for (String g : gained) if (!g.startsWith("item:minecraft:")) report.add("  " + g + "  <- " + firstSource.get(g));
            }
        }

        // §140, no circular progression: the Odyssey and the routes to every new star must come from Sol and Halcyon alone
        // (the game with every Stage 6 world and deep-space place taken away), and each deep-space place from the places
        // before it.
        Set<String> stage6 = new HashSet<>();
        for (Planet p : Planets.ALL) if (!MigrationCheck.OLD_PLACES.contains(p.id())) stage6.add(place(p.id()));
        Set<String> withoutStage6 = closure(seeds, rule -> rule.gives().stream().noneMatch(stage6::contains));
        List<String> needStage6 = new ArrayList<>();
        for (String m : List.of(know("ship_odyssey"), know("research_route_elysian"), know("research_route_obsidian"), know("research_route_nyx"),
            know("research_site_derelict_field"), item("flagship_yard"), item("deep_space_observatory"), item(Upgrade.FUSION_DRIVE.item()))) {
            if (!withoutStage6.contains(m)) needStage6.add(m);
        }
        report.add("WITHOUT STAGE 6 PLACES: " + withoutStage6.stream().filter(s -> s.startsWith("item:starhaven:")).count()
            + " Starhaven items still obtainable; Odyssey/routes needing a Stage 6 place: " + needStage6);
        check(needStage6.isEmpty(), "circular progression: these need a Stage 6 place first: " + needStage6);

        // what must be obtainable: every Starhaven item except those that are not survival items by design
        Map<String, String> notSurvival = notSurvivalByDesign();
        List<String> missing = new ArrayList<>();
        int total = 0;
        for (Item i : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(i);
            if (!id.getNamespace().equals(Starhaven.MOD_ID)) continue;
            total++;
            if (notSurvival.containsKey(id.getPath())) continue;
            if (!have.contains("item:" + id)) missing.add(id.toString());
        }
        // and the milestones of the brief: Odyssey, every star, every deep-space place
        List<String> milestones = new ArrayList<>(List.of(know("ship_odyssey"), know(com.starhaven.capstone.InterstellarNavArray.ROUTE)));
        for (Planet p : Planets.ALL) milestones.add(place(p.id()));
        for (SurveyTarget t : SurveyTargets.all()) milestones.add(know(t.result()));
        for (Research res : Research.values()) milestones.add(know(res.id()));
        for (Projects.Project pr : Projects.ALL) milestones.add(know(pr.reward()));
        List<String> unreached = milestones.stream().filter(m -> !have.contains(m)).toList();

        report.add(0, "Starhaven progression audit: " + total + " Starhaven items, " + (total - notSurvival.size()) + " survival items, "
            + missing.size() + " unobtainable; " + rules.size() + " rules (" + worldBlocks + " world blocks, " + lootTables
            + " loot tables, " + recipes + " vanilla recipes, " + FabricatorRecipes.all().size() + " Fabricator blueprints), "
            + r + " rounds; milestones unreached: " + unreached);
        report.add(1, "UNOBTAINABLE: " + missing);
        report.add(2, "NOT SURVIVAL BY DESIGN: " + notSurvival);
        List<String> order = new ArrayList<>();
        for (String m : milestones) order.add(m + "@" + round.getOrDefault(m, -1));
        report.add(3, "MILESTONE ROUNDS: " + order);
        // why: every rule that would give something missing, with its unmet needs
        List<String> why = new ArrayList<>();
        List<String> wanted = new ArrayList<>(unreached);
        for (String m : missing) wanted.add("item:" + m);
        for (String w : wanted) {
            boolean any = false;
            for (Rule rule : rules) {
                if (!rule.gives().contains(w)) continue;
                any = true;
                List<String> unmet = new ArrayList<>();
                for (Need n : rule.needs()) if (n.anyOf().stream().noneMatch(have::contains)) unmet.add(String.join("|", n.anyOf()));
                why.add("  " + w + " <- " + rule.source() + " needs " + unmet);
            }
            if (!any) why.add("  " + w + " <- no source at all");
        }
        report.add(4, "WHY:\n" + String.join("\n", why));
        // Stage 7D: every equipment-family item (and the Suit Seal Kit) is survival-obtainable, and never before the
        // planetary material it is made from (crafting recipes and the Fabricator, both read from the real data above)
        List<String> equipment = new ArrayList<>();
        for (Item i : com.starhaven.equipment.EquipmentItems.all()) {
            String token = item(i);
            check(have.contains(token), "equipment not obtainable: " + token);
            if (i instanceof net.minecraft.world.item.TieredItem t) {
                String material = item(t.getTier().getRepairIngredient().getItems()[0].getItem());
                check(round.getOrDefault(token, 0) >= round.getOrDefault(material, 0), token + " before its material " + material);
            }
            equipment.add(BuiltInRegistries.ITEM.getKey(i).getPath() + "@" + round.getOrDefault(token, -1));
        }
        report.add(5, "STAGE 7D EQUIPMENT ROUNDS: " + equipment);
        try {
            Files.write(Path.of("progression-report.txt"), report, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Starhaven.LOG.error("progression report", e);
        }
        Starhaven.LOG.info("[gametest] progression: {}", report.get(0));
        Starhaven.LOG.info("[gametest] progression unobtainable: {}", missing);
        check(missing.isEmpty(), "unobtainable survival items: " + missing);
        check(unreached.isEmpty(), "progression milestones never reached: " + unreached);
        h.succeed();
    }

    /**
     * Writes every Starhaven registry id (blocks, items, entities, block entities, menus, sounds, data components,
     * creative tabs, features, dimensions) to {@code registry-ids.txt}, for the id contract (STAGE6_CONTENT.md) and for
     * checking (with {@code tools/check/check_ids.py}) that no id of an earlier release disappeared.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void registryIdsAreListed(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        List<String> out = new ArrayList<>();
        dump(out, "block", BuiltInRegistries.BLOCK);
        dump(out, "item", BuiltInRegistries.ITEM);
        dump(out, "entity", BuiltInRegistries.ENTITY_TYPE);
        dump(out, "block_entity", BuiltInRegistries.BLOCK_ENTITY_TYPE);
        dump(out, "menu", BuiltInRegistries.MENU);
        dump(out, "sound", BuiltInRegistries.SOUND_EVENT);
        dump(out, "data_component", BuiltInRegistries.DATA_COMPONENT_TYPE);
        dump(out, "creative_tab", BuiltInRegistries.CREATIVE_MODE_TAB);
        dump(out, "feature", BuiltInRegistries.FEATURE);
        dump(out, "chunk_generator", BuiltInRegistries.CHUNK_GENERATOR);
        for (ResourceLocation f : server.getResourceManager().listResources("dimension", id -> id.getPath().endsWith(".json")).keySet()) {
            if (f.getNamespace().equals(Starhaven.MOD_ID)) out.add("dimension " + f.getPath().substring(10, f.getPath().length() - 5));
        }
        Collections.sort(out);
        try {
            Files.write(Path.of("registry-ids.txt"), out, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GameTestAssertException("registry-ids.txt: " + e);
        }
        Starhaven.LOG.info("[gametest] registry ids: {} Starhaven ids listed", out.size());
        // Stage 7J: which block states hide their neighbours' faces, and on which sides (canOcclude + a full face of the
        // occlusion shape), for tools/check/check_occlusion.py: wherever the model does not close that face, the culled
        // faces behind it show through (an x-ray hole). One line per state: "<path> <props or -> <faces>".
        List<String> occ = new ArrayList<>();
        for (var e : BuiltInRegistries.BLOCK.entrySet()) {
            if (!e.getKey().location().getNamespace().equals(Starhaven.MOD_ID)) continue;
            for (var st : e.getValue().getStateDefinition().getPossibleStates()) {
                if (!st.canOcclude()) continue;
                List<String> faces = new ArrayList<>();
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.values()) {
                    boolean full;
                    try {
                        full = net.minecraft.world.level.block.Block.isFaceFull(st.getFaceOcclusionShape(
                            net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d), d);
                    } catch (RuntimeException ex) {
                        full = true;
                    }
                    if (full) faces.add(d.getSerializedName());
                }
                if (faces.isEmpty()) continue;
                List<String> props = new ArrayList<>();
                for (var p : st.getProperties()) props.add(p.getName() + "=" + net.minecraft.Util.getPropertyName(p, st.getValue(p)));
                Collections.sort(props);
                occ.add(e.getKey().location().getPath() + " " + (props.isEmpty() ? "-" : String.join(",", props)) + " " + String.join(",", faces));
            }
        }
        Collections.sort(occ);
        try {
            Files.write(Path.of("block-occlusion.txt"), occ, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new GameTestAssertException("block-occlusion.txt: " + e);
        }
        h.succeed();
    }

    private static <T> void dump(List<String> out, String kind, net.minecraft.core.Registry<T> registry) {
        for (ResourceLocation id : registry.keySet()) if (id.getNamespace().equals(Starhaven.MOD_ID)) out.add(kind + " " + id.getPath());
    }

    private void give(String token, String source) {
        if (have.add(token)) firstSource.put(token, source);
    }

    /** The fixpoint from {@code seeds} using only the rules {@code allowed} accepts (does not touch {@link #have}). */
    private Set<String> closure(Set<String> seeds, java.util.function.Predicate<Rule> allowed) {
        Set<String> got = new HashSet<>(seeds);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Rule rule : rules) {
                if (!allowed.test(rule)) continue;
                boolean ok = true;
                for (Need n : rule.needs()) if (n.anyOf().stream().noneMatch(got::contains)) { ok = false; break; }
                if (ok) for (String g : rule.gives()) changed |= got.add(g);
            }
        }
        return got;
    }

    private boolean satisfied(Rule rule) {
        for (Need n : rule.needs()) {
            boolean any = false;
            for (String t : n.anyOf()) if (have.contains(t)) { any = true; break; }
            if (!any) return false;
        }
        return true;
    }

    /**
     * Items that are deliberately not survival items: retired (kept registered for old worlds, no recipe) or creative
     * helpers. Each with the reason; nothing else may be unobtainable.
     */
    private static Map<String, String> notSurvivalByDesign() {
        Map<String, String> m = new TreeMap<>();
        m.put("emergency_beacon", "Emergency Recovery Beacon, retired in Stage 5 (id kept, salvages into parts, no recipe)");
        // radiation removed (DECISIONS 111): the gear that existed only for it is retired the same way
        m.put("suit_radiation_shielding", "Suit Module: Radiation Shielding, retired with radiation (id kept, salvages into parts, no recipe)");
        m.put("upgrade_radiation_shielding", "Ship Upgrade: Radiation Shielding, retired with radiation (id kept, salvages into parts, no recipe)");
        m.put("habitat_radiation_lining", "Habitat Radiation Lining, retired with radiation (id kept, salvages into parts, no recipe)");
        // the Odyssey's protected structure (unbreakable in survival, no loot table): items exist for creative building only
        for (String s : List.of("odyssey_hull", "odyssey_deck", "odyssey_hangar_field", "odyssey_viewport")) {
            m.put(s, "protected Odyssey structure (unbreakable, no drops): creative building only");
        }
        // natural fixtures that a machine must be built on (power and resources come from the world, not from a carried
        // block): mining one yields its rock or ore, never the fixture itself; the block items exist for creative building
        m.put("hydrothermal_vent", "natural fixture for the Vent Generator (Europa, Neridia): mining yields vent rock");
        m.put("geyser_vent", "natural fixture for the Geyser Tap (Enceladus): mining yields tiger-stripe ice");
        m.put("ferrus_lode", "natural fixture for the Deep Drill (Ferrus): mining yields 2-4 raw iron");
        for (String id : m.keySet()) check(BuiltInRegistries.ITEM.containsKey(Starhaven.id(id)), "excluded item " + id + " exists");
        return m;
    }

    // ------------------------------------------------------------------ travel (mirrors Travel.routeProblem)

    private void travelRules() {
        // a craft: the Skylark from its kit; Kestrel/Wayfarer/Condor from Shipyard blueprints; the Odyssey from the yard
        rule("Skylark kit", all(item("skylark_kit")), know("ship_skylark"), know("ship_shuttle"));
        for (Shipyard.Blueprint b : Shipyard.BLUEPRINTS) {
            List<Need> needs = all(item("shipyard_console"), item("docking_port"), know(b.research()));
            if (b.orbitOnly()) needs.add(Need.of(place("earth_orbit")));     // Wayfarer: built at an orbital pad
            for (Shipyard.Part p : b.parts()) needs.add(Need.of(item(p.item())));
            String ship = b.ship().name().toLowerCase(Locale.ROOT);
            if (b.ship().shuttle()) rule("Shipyard " + ship, needs, know("ship_" + ship), know("ship_shuttle"));
            else rule("Shipyard " + ship, needs, know("ship_" + ship));
        }
        List<Need> yard = all(item("flagship_yard"), place("earth_orbit"));     // an orbital Flagship Yard
        for (FlagshipYard.Stage s : FlagshipYard.STAGES) for (Shipyard.Part p : s.parts()) yard.add(Need.of(item(p.item())));
        rule("Flagship Yard (all stages)", yard, know("ship_odyssey"));
        // interstellar: a Wayfarer or the Odyssey with a star drive (Interstellar Drive or Fold Drive Mk II)
        rule("star drive", all(item(Upgrade.INTERSTELLAR_DRIVE.item())), know("star_drive"));
        rule("star drive", all(item(Upgrade.FOLD_DRIVE.item())), know("star_drive"));

        for (Planet p : Planets.ALL) {
            if (p.id().equals("earth")) continue;
            Planets.Star star = Planets.star(p);
            boolean sol = star.equals(Planets.SOL);
            List<Need> needs = new ArrayList<>();
            boolean deepPlace = com.starhaven.deepspace.DeepSpacePlaces.Place.of(p) != null;
            if (sol) {
                needs.add(Need.of(know("ship_shuttle"), know("ship_wayfarer"), know("ship_odyssey")));
                // routeProblem: leaving the Earth-Moon system needs Deep-Space Navigation (research_deep_space)
                if (!p.system().equals("earth")) needs.add(Need.of(know(Research.DEEP_SPACE.id())));
                // routeProblem: Mercury/Venus thermal shielding; Jupiter/Saturn deep-space drive (no radiation shielding
                // since radiation was removed)
                if (p.system().equals("mercury") || p.system().equals("venus")) needs.add(Need.of(item(Upgrade.THERMAL_SHIELDING.item())));
                if (p.system().equals("jupiter") || p.system().equals("saturn")) needs.add(Need.of(item(Upgrade.DEEP_SPACE_DRIVE.item())));
                // routeProblem: landing through an atmosphere (Mars, Titan, Venus) needs a Heat Shield; Venus a Pressure Hull
                if (p == Planets.MARS || p == Planets.TITAN || p == Planets.VENUS) needs.add(Need.of(item(Upgrade.HEAT_SHIELD.item())));
                if (p == Planets.VENUS) needs.add(Need.of(item(Upgrade.PRESSURE_HULL.item())));
                // an orbit is arrived at through a station: a shuttle founds one with a Station Kit (Travel.options
                // NEW_STATION), or the Odyssey parks there by itself
                if (p.orbit()) {
                    needs.add(Need.of(know("ship_odyssey"), item("station_kit")));
                }
            } else {
                // another star: a Wayfarer or the Odyssey, a star drive, the route (routeProblem: interstellar)
                needs.add(Need.of(know("ship_wayfarer"), know("ship_odyssey")));
                needs.add(Need.of(know("star_drive")));
                needs.add(Need.of(know(Travel.routeResearch(star))));
                // orbits there: only the Odyssey parks without a station (the Wayfarer cannot found one, and no
                // shuttle crosses between stars on its own)
                if (p.orbit()) needs.add(Need.of(know("ship_odyssey")));
                // the Deep Space Drive is needed to leave for the outer system first (Halcyon jump from Saturn orbit)
                needs.add(Need.of(item(Upgrade.DEEP_SPACE_DRIVE.item())));
                needs.add(Need.of(know(Research.DEEP_SPACE.id())));
            }
            // deep space: listed only once surveyed (DeepSpacePlaces.visibleTo)
            if (deepPlace) needs.add(Need.of(know(com.starhaven.deepspace.DeepSpacePlaces.Place.of(p).research())));
            rule("travel to " + p.id(), needs, place(p.id()));
        }
    }

    // ------------------------------------------------------------------ world blocks and creatures per dimension

    private static final Pattern ID = Pattern.compile("\"([a-z0-9_.-]+:[a-z0-9_./-]+)\"");

    private int worldRules(MinecraftServer server, ServerLevel testLevel, List<String> report) {
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        var placed = server.registryAccess().registryOrThrow(Registries.PLACED_FEATURE);
        var configured = server.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        int count = 0;
        Map<Block, Set<String>> blockPlaces = new LinkedHashMap<>();
        Map<EntityType<?>, Set<String>> mobPlaces = new LinkedHashMap<>();
        for (Planet p : Planets.ALL) {
            // the GameTest server does not open the datapack dimensions: read each one's level stem (generator)
            ChunkGenerator gen;
            ServerLevel lvl = server.getLevel(p.dimension());
            if (lvl != null) {
                gen = lvl.getChunkSource().getGenerator();
            } else {
                ResourceLocation dim = p.dimension().location();
                var res = server.getResourceManager().getResource(ResourceLocation.fromNamespaceAndPath(dim.getNamespace(),
                    "dimension/" + dim.getPath() + ".json"));
                check(res.isPresent(), "dimension file of " + p.id());
                try (var reader = res.get().openAsReader()) {
                    gen = net.minecraft.world.level.dimension.LevelStem.CODEC.parse(ops, com.google.gson.JsonParser.parseReader(reader))
                        .getOrThrow(e -> new GameTestAssertException(p.id() + ": " + e)).generator();
                } catch (IOException e) {
                    throw new GameTestAssertException(p.id() + ": " + e);
                }
            }
            Deque<String> todo = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            StringBuilder text = new StringBuilder();
            ChunkGenerator.CODEC.encodeStart(ops, gen).result().ifPresent(j -> text.append(j));
            if (gen instanceof NoiseBasedChunkGenerator noise) {
                NoiseGeneratorSettings.DIRECT_CODEC.encodeStart(ops, noise.generatorSettings().value()).result().ifPresent(j -> text.append(j));
            }
            for (Holder<Biome> biome : gen.getBiomeSource().possibleBiomes()) {
                for (HolderSet<PlacedFeature> step : biome.value().getGenerationSettings().features()) {
                    for (Holder<PlacedFeature> f : step) {
                        PlacedFeature.DIRECT_CODEC.encodeStart(ops, f.value()).result().ifPresent(j -> text.append(j));
                    }
                }
                for (MobCategory cat : MobCategory.values()) {
                    for (var spawn : biome.value().getMobSettings().getMobs(cat).unwrap()) {
                        mobPlaces.computeIfAbsent(spawn.type, k -> new TreeSet<>()).add(p.id());
                    }
                }
            }
            // follow references to registered features (random selectors and the like name them by id)
            String scan = text.toString();
            while (true) {
                Matcher m = ID.matcher(scan);
                StringBuilder more = new StringBuilder();
                while (m.find()) {
                    ResourceLocation rl = ResourceLocation.tryParse(m.group(1));
                    if (rl == null || !seen.add(rl.toString())) continue;
                    if (BuiltInRegistries.BLOCK.containsKey(rl)) {
                        blockPlaces.computeIfAbsent(BuiltInRegistries.BLOCK.get(rl), k -> new TreeSet<>()).add(p.id());
                    }
                    if (placed.containsKey(rl)) PlacedFeature.DIRECT_CODEC.encodeStart(ops, placed.get(rl)).result().ifPresent(more::append);
                    if (configured.containsKey(rl)) {
                        net.minecraft.world.level.levelgen.feature.ConfiguredFeature.DIRECT_CODEC.encodeStart(ops, configured.get(rl))
                            .result().ifPresent(more::append);
                    }
                }
                if (more.isEmpty()) break;
                scan = more.toString();
            }
        }
        // creatures spawn through the shared creature spawner (CreatureSpawning), each on its species' world
        for (var sp : com.starhaven.creature.CreatureSpecies.ALL_WORLDS) {
            mobPlaces.computeIfAbsent(com.starhaven.creature.Creatures.type(sp), k -> new TreeSet<>()).add(sp.planet());
        }
        // Blocks placed by code (sites, stations, wrecks) are not in any feature's data: their containers' loot tables
        // and data terminals are covered by lootRules; their structure blocks are listed here, per place.
        for (var e : codePlacedBlocks().entrySet()) {
            ResourceLocation rl = Starhaven.id(e.getKey());
            check(BuiltInRegistries.BLOCK.containsKey(rl), "code-placed block " + rl + " registered");
            blockPlaces.computeIfAbsent(BuiltInRegistries.BLOCK.get(rl), k -> new TreeSet<>()).addAll(e.getValue());
        }
        // Stage 7E: the ancient ruins, from their own plans (every design of every ruin structure, at its world)
        for (var st : server.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            if (!(st instanceof com.starhaven.ancient.ruin.RuinStructure rs)) continue;
            for (String d : rs.designs()) {
                var plan = com.starhaven.ancient.ruin.RuinPlans.build(d, rs.palette(), BlockPos.ZERO, net.minecraft.world.level.block.Rotation.NONE, 1L);
                for (BlockState s : plan.blocks().values()) {
                    if (!s.isAir()) blockPlaces.computeIfAbsent(s.getBlock(), k -> new TreeSet<>()).add(rs.palette());
                }
                for (var sp : plan.spawns()) {
                    mobPlaces.computeIfAbsent(BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(sp.entity())), k -> new TreeSet<>()).add(rs.palette());
                }
            }
        }
        // drops of every world block, with every reasonable tool
        List<ItemStack> tools = new ArrayList<>();
        tools.add(ItemStack.EMPTY);
        for (Item t : List.of(Items.DIAMOND_PICKAXE, Items.DIAMOND_SHOVEL, Items.DIAMOND_AXE, Items.DIAMOND_HOE, Items.SHEARS)) tools.add(new ItemStack(t));
        ItemStack silk = new ItemStack(Items.DIAMOND_PICKAXE);
        silk.enchant(server.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.SILK_TOUCH), 1);
        tools.add(silk);
        BlockPos at = testLevel.getSharedSpawnPos();
        for (var e : blockPlaces.entrySet()) {
            Block b = e.getKey();
            Set<String> drops = new TreeSet<>();
            var states = b.getStateDefinition().getPossibleStates();
            // Stage 7F: blocks with few states get more rolls, so a rare drop (a sapling from leaves, 5 %) shows up
            int rolls = Math.max(6, 120 / states.size());
            for (BlockState s : states) {
                for (ItemStack tool : tools) {
                    for (int roll = 0; roll < rolls; roll++) {
                        try {
                            for (ItemStack d : Block.getDrops(s, testLevel, at, null, null, tool)) drops.add(item(d.getItem()));
                        } catch (RuntimeException ex) {
                            // a loot table that needs more context than a bare block break: skip this combination
                        }
                    }
                }
            }
            if (drops.isEmpty()) continue;
            count++;
            List<String> where = new ArrayList<>();
            for (String pl : e.getValue()) where.add(place(pl));
            rule("mine " + BuiltInRegistries.BLOCK.getKey(b) + " on " + e.getValue(), List.of(new Need(where)), drops);
        }
        // creatures: their loot tables, rolled (and their scanner discovery is in knowledgeRules)
        for (var e : mobPlaces.entrySet()) {
            ResourceLocation id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey());
            List<String> where = new ArrayList<>();
            for (String pl : e.getValue()) where.add(place(pl));
            rule("creature " + id + " present", List.of(new Need(where)), know("creature:" + id));
            if (!id.getNamespace().equals(Starhaven.MOD_ID)) continue;
            Entity mob = e.getKey().create(testLevel);
            if (!(mob instanceof LivingEntity living)) continue;
            LootTable table = server.reloadableRegistries().getLootTable(living.getLootTable());
            Set<String> drops = new TreeSet<>();
            for (int roll = 0; roll < 100; roll++) {
                try {
                    LootParams params = new LootParams.Builder(testLevel).withParameter(LootContextParams.THIS_ENTITY, mob)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(at))
                        .withParameter(LootContextParams.DAMAGE_SOURCE, testLevel.damageSources().generic()).create(LootContextParamSets.ENTITY);
                    for (ItemStack d : table.getRandomItems(params)) drops.add(item(d.getItem()));
                } catch (RuntimeException ex) {
                    break;
                }
            }
            mob.discard();
            if (!drops.isEmpty()) rule("hunt " + id, List.of(new Need(where)), drops);
        }
        report.add("WORLD BLOCKS: " + blockPlaces.size() + " block kinds in the worlds' generators, " + mobPlaces.size() + " creature kinds");
        return count;
    }

    /**
     * Structure blocks that only code places (site plans, wrecks, stations), by place. Only those whose item is not
     * otherwise craftable matter; the list is checked against the registry.
     */
    private static Map<String, List<String>> codePlacedBlocks() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        // Each block below is placed by Java features (growth, sites, wrecks), not by feature data; every one was counted
        // on a really generated world by the world checks (halcyoncheck, elysiancheck, obsidiancheck, nyxcheck,
        // deepspacecheck: TESTING.md, Stage 6 release) or is placed by the named class.
        at(m, List.of("moon", "mars", "mercury", "venus", "asteroid_belt", "europa", "titan", "enceladus"), "weathered_hull"); // science.Sites, DestinationSites
        at(m, List.of("europa"), "hydrothermal_vent", "vent_rock");                       // DestinationFeatures
        at(m, List.of("saturn_orbit"), "ring_ice");                                        // DestinationFeatures
        at(m, List.of("enceladus"), "geyser_vent");                                        // DestinationFeatures
        at(m, List.of("viridia"), "parasol_cap", "glowfrond", "sporebell", "sporewood", "threadleaf_crop", "sunpod_crop");
        at(m, List.of("neridia"), "glowcoral", "tidefan", "lantern_kelp", "brinebloom", "hydrothermal_vent", "vent_rock");
        at(m, List.of("aetheris"), "windreed", "aether_moss", "driftvine", "skybell");
        at(m, List.of("vulkar"), "cinderbrush", "ashcap", "ember_moss", "emberbloom");    // HalcyonFeatures (emberbloom: by lava)
        at(m, List.of("zephyria"), "plume_leaves", "zephyr_grass", "skyblossom", "gossamer_puff", "gossamer_crop", "cliffbell", "cloudwood",
            "windglass", "cascade_fern");                                                   // ElysianFeatures (cascade fern: wet vales)
        at(m, List.of("aurora"), "glowwood", "glowwood_leaves", "duskbloom_leaves", "prism_grass", "aurora_lily", "lumen_fern", "mistreed",
            "glowcap", "sweetglow_crop", "vitalis_crop");
        at(m, List.of("pelagia"), "sunreef_coral", "spiralpalm", "spiralpalm_fronds", "sunfrond", "tidebloom", "seagrape_crop");
        at(m, List.of("ferrus"), "metal_lichen", "rustcap", "wireweed", "ferrus_lode", "magnetite");
        at(m, List.of("tempest"), "storm_grass", "ion_reed", "static_bloom", "spire_rock");
        at(m, List.of("infernum"), "pyre_cap", "glass_thorn", "thermal_bloom");
        at(m, List.of("noctis"), "gloomwood_canopy", "gloomwood_log", "duskfern", "veilgrass", "lumicap", "lumicap_stem", "shadebloom",
            "glimmershroom", "lantern_pod", "starwort");
        at(m, List.of("glacius"), "frostbloom", "rime_lichen", "rime_crystal", "thermal_moss");  // NyxFeatures (moss by the vents)
        at(m, List.of("umbra"), "umbral_thistle", "voidbloom", "graviton_crystal", "drift_moss", "gravity_well_core");
        // deep space wrecks, station and ark (deepspace.Designs), nebula scenery (DeepSpaceSites)
        at(m, List.of("derelict_field", "abandoned_station", "elysian_derelict", "ember_nebula"), "derelict_hull", "scorched_hull",
            "rusted_grating", "broken_machinery", "cracked_viewport", "weathered_panel", "weathered_floor", "emergency_light", "dead_console",
            "livery_hull");
        at(m, List.of("elysian_derelict"), "cryo_pod");
        at(m, List.of("ember_nebula"), "ember_rock");
        // Stage 7C: the staging orbits' small wrecks (geology.OrbitalWreck) and Enceladus' plume frost (geology.PlumeFrost)
        at(m, List.of("lunar_orbit", "mars_orbit", "halcyon_orbit", "elysian_orbit", "obsidian_orbit", "nyx_orbit"), "derelict_hull",
            "rusted_grating", "emergency_light", "dead_console");
        at(m, List.of("enceladus"), "plume_crystal_cluster");
        return m;
    }

    private static void at(Map<String, List<String>> m, List<String> places, String... blocks) {
        for (String b : blocks) {
            List<String> l = new ArrayList<>(m.getOrDefault(b, List.of()));
            l.addAll(places);
            m.put(b, l);
        }
    }

    // ------------------------------------------------------------------ site containers and data terminals

    private int lootRules(MinecraftServer server, ServerLevel level) {
        int n = 0;
        var rm = server.getResourceManager();
        Vec3 origin = Vec3.atCenterOf(level.getSharedSpawnPos());
        for (ResourceLocation file : rm.listResources("loot_table", id -> id.getPath().endsWith(".json")).keySet()) {
            if (!file.getNamespace().equals(Starhaven.MOD_ID)) continue;
            String path = file.getPath().substring("loot_table/".length(), file.getPath().length() - ".json".length());
            if (!path.startsWith("chests/")) continue;      // block and entity tables are handled with their blocks/creatures
            String where = chestPlace(path.substring("chests/".length()));
            check(where != null, "the audit knows where loot table " + path + " is found");
            check(Planets.byId(where).isPresent(), "loot table " + path + " place " + where);
            LootTable table = server.reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id(path)));
            Set<String> drops = new TreeSet<>();
            for (int roll = 0; roll < 200; roll++) {
                LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, origin).create(LootContextParamSets.CHEST);
                for (ItemStack d : table.getRandomItems(params)) drops.add(item(d.getItem()));
            }
            check(!drops.isEmpty(), "loot table " + path + " gives something");
            rule("site container " + path + " on " + where, all(place(where)), drops);
            n++;
        }
        // data terminals (Sites.loot): one sample each, at the site of their world
        Map<String, Supplier<Item>> terminals = new LinkedHashMap<>();
        rule("data terminal (Moon sites)", all(place("moon")), item(com.starhaven.registry.ModItems.PROBE_DATA_CORE),
            item(com.starhaven.registry.ModItems.ROVER_DRIVE_UNIT), item(com.starhaven.registry.ModItems.OUTPOST_RESEARCH_LOG));
        rule("data terminal (Mars sites)", all(place("mars")), item(com.starhaven.registry.ModItems.SURVEY_RECORDS),
            item(com.starhaven.registry.ModItems.EXOSUIT_ACTUATOR_DATA), item(com.starhaven.registry.ModItems.VEHICLE_BAY_SCHEMATICS),
            item(com.starhaven.registry.ModItems.EMERGENCY_SHELTER_PACK), item(com.starhaven.registry.ModItems.ATMOSPHERIC_SAMPLE));
        // DestinationSites.kind: one site kind per Stage 4 destination
        rule("data terminal Helios (Mercury)", all(place("mercury")), item(com.starhaven.registry.ModItems.THERMAL_SURVEY_DATA));
        rule("data terminal Venera (Venus)", all(place("venus")), item(com.starhaven.registry.ModItems.PROBE_TELEMETRY));
        rule("data terminal Prospector (belt)", all(place("asteroid_belt")), item(com.starhaven.registry.ModItems.MINING_SURVEY_LOG));
        rule("data terminal Magnetosphere (Jupiter orbit)", all(place("jupiter_orbit")), item(com.starhaven.registry.ModItems.MAGNETOSPHERE_DATA));
        rule("data terminal Abyssal (Europa)", all(place("europa")), item(com.starhaven.registry.ModItems.OCEAN_SAMPLES));
        rule("data terminal Ring buoy (Saturn orbit)", all(place("saturn_orbit")), item(com.starhaven.registry.ModItems.RING_PARTICLE_DATA));
        rule("data terminal Methane rig (Titan)", all(place("titan")), item(com.starhaven.registry.ModItems.HYDROCARBON_SAMPLES));
        rule("data terminal Plume (Enceladus)", all(place("enceladus")), item(com.starhaven.registry.ModItems.PLUME_CRYSTAL));
        return n;
    }

    /** Where each chest loot table's containers stand (from the site code that names it). */
    private static String chestPlace(String name) {
        if (name.equals("abandoned_outpost")) return "moon";                                   // science.Sites
        if (List.of("buried_lab", "cargo_lander", "mining_rig", "survey_station", "unfinished_habitat").contains(name)) return "mars"; // MarsSites
        for (String prefix : List.of("elysian_site_", "halcyon_probe_", "nyx_site_", "obsidian_recorder_", "obsidian_site_")) {
            if (name.startsWith(prefix)) {
                String world = name.substring(prefix.length());
                if (!world.equals("orbit")) return world;
                return prefix.startsWith("elysian") ? "elysian_orbit" : prefix.startsWith("halcyon") ? "halcyon_orbit"
                    : prefix.startsWith("nyx") ? "nyx_orbit" : "obsidian_orbit";
            }
        }
        if (name.startsWith("orbital_wreck_")) return name.substring("orbital_wreck_".length());   // Stage 7C geology.OrbitalWreck
        if (name.startsWith("ruins/")) {                                                        // Stage 7E ancient ruins
            String t = name.substring("ruins/".length());
            if (t.equals("cell_cradle")) return "moon";
            if (t.equals("reliquary_bastion")) return "mars";
            if (t.equals("reliquary_hollowmaw")) return "viridia";
            if (t.equals("reliquary_gyre")) return "jupiter_orbit";
            for (Planet p : Planets.ALL) if (t.endsWith("_" + p.id())) return p.id();
        }
        if (name.startsWith("deep_space/")) {                                                   // deepspace.Designs
            String t = name.substring("deep_space/".length());
            if (t.startsWith("ark_")) return "elysian_derelict";
            if (t.startsWith("derelict_")) return "derelict_field";
            if (t.startsWith("station_")) return "abandoned_station";
            if (t.equals("erebus_watch")) return "erebus_black_hole";
            if (t.equals("nebula_rig")) return "ember_nebula";
        }
        return null;
    }

    // ------------------------------------------------------------------ vanilla recipes

    private int recipeRules(MinecraftServer server) {
        int n = 0;
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            ItemStack out = holder.value().getResultItem(server.registryAccess());
            if (out.isEmpty()) continue;
            String result = item(out.getItem());
            if (result.startsWith("item:minecraft:") && !usesStarhaven(holder)) continue;
            List<Need> needs = new ArrayList<>();
            for (Ingredient ing : holder.value().getIngredients()) {
                if (ing.isEmpty()) continue;
                List<String> any = new ArrayList<>();
                for (ItemStack s : ing.getItems()) any.add(item(s.getItem()));
                if (!any.isEmpty()) needs.add(new Need(any));
            }
            rule("recipe " + holder.id(), needs, result);
            n++;
        }
        return n;
    }

    private static boolean usesStarhaven(RecipeHolder<?> holder) {
        for (Ingredient ing : holder.value().getIngredients()) {
            for (ItemStack s : ing.getItems()) if (BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(Starhaven.MOD_ID)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the Fabricator

    private void fabricatorRules() {
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            List<Need> needs = new ArrayList<>();
            needs.add(Need.of(item("fabricator")));
            if (r.requiresDiscovery() != null) needs.add(Need.of(know(r.requiresDiscovery())));
            for (FabricatorRecipe.Part part : r.parts()) {
                if (part.item() != null) {
                    needs.add(Need.of(item(part.item())));
                } else {
                    List<String> any = new ArrayList<>();
                    BuiltInRegistries.ITEM.getTag(part.tag()).ifPresent(set -> set.forEach(hi -> any.add(item(hi.value()))));
                    check(!any.isEmpty(), "Fabricator " + r.id() + ": tag " + part.tag().location() + " is empty");
                    needs.add(new Need(any));
                }
            }
            rule("Fabricator " + r.id(), needs, item(r.result()));
        }
    }

    /** Stage 7F: the Galley's recipes (code, not the recipe manager): the Galley + one of each part's items (+ a bowl). */
    private void galleyRules() {
        for (com.starhaven.wildlife.GalleyRecipes.Recipe r : com.starhaven.wildlife.GalleyRecipes.all()) {
            List<Need> needs = new ArrayList<>();
            needs.add(Need.of(item("galley")));
            for (com.starhaven.wildlife.GalleyRecipes.Part part : r.parts()) {
                needs.add(new Need(part.items().stream().map(ProgressionGameTests::item).toList()));
            }
            if (r.bowl()) needs.add(Need.of(item(Items.BOWL)));
            rule("Galley " + r.id(), needs, item(r.result().get()));
        }
    }

    // ------------------------------------------------------------------ research, discoveries, capstones, surveys, projects

    private void knowledgeRules() {
        // the Research Station analyses samples (Research): station + samples + prerequisites
        for (Research res : Research.values()) {
            List<Need> needs = all(item("research_station"), item(res.sample()));
            for (String pre : res.prerequisites) needs.add(Need.of(know(pre)));
            rule("research " + res.id(), needs, know(res.id()));
        }
        // scanner discoveries: a block discovery is made where its block stands, i.e. where its sample drops; a creature
        // discovery where the creature lives
        for (Discovery d : Discoveries.ALL) {
            if (d.creature() != null) {
                String c = d.creature().contains(":") ? d.creature() : Starhaven.MOD_ID + ":" + d.creature();
                rule("scan " + d.id(), all(item("scanner"), "know:creature:" + c), know(d.id()));
            } else {
                rule("scan " + d.id(), all(item("scanner"), item(d.icon())), know(d.id()));
            }
        }
        // capstones: the Deep-Space Relay works only in Saturn orbit; the Interstellar Navigation Array in any orbit with
        // the relay online teaches the Halcyon route (InterstellarNavArray.ROUTE). Both run on power (Battery Banks).
        rule("Deep-Space Relay in Saturn orbit", all(item("deep_space_relay"), place("saturn_orbit"), item("battery_bank")), know("relay_online"));
        rule("Interstellar Navigation Array", all(item("interstellar_nav_array"), know("relay_online"), item("battery_bank")),
            know(com.starhaven.capstone.InterstellarNavArray.ROUTE));
        // Deep-Space Observatory surveys (SurveyTarget): the observatory in an orbit, any one prerequisite, calibration
        for (SurveyTarget t : SurveyTargets.all()) {
            List<Need> needs = all(item("deep_space_observatory"), place("earth_orbit"), item("battery_bank"));
            if (!t.needsAny().isEmpty()) needs.add(new Need(t.needsAny().stream().map(ProgressionGameTests::know).toList()));
            for (SurveyTarget.Part p : t.calibration()) needs.add(Need.of(item(p.get())));
            rule("observatory survey " + t.id(), needs, know(t.result()));
        }
        // science projects (Projects): the console at its place, every stage's parts, power
        for (Projects.Project pr : Projects.ALL) {
            List<Need> needs = all(item("project_console"), place(pr.place()), item("battery_bank"));
            for (Projects.Stage st : pr.stages()) for (Shipyard.Part p : st.parts()) needs.add(Need.of(item(p.item())));
            rule("science project " + pr.id(), needs, know(pr.reward()));
        }
    }

    // ------------------------------------------------------------------ machine products (not recipes)

    private void machineRules() {
        Need power = new Need(List.of(item("battery_bank"), item("battery"), item("solar_panel")));
        List<String> orbits = Planets.ALL.stream().filter(Planet::orbit).map(p -> place(p.id())).toList();
        List<String> cold = Planets.ALL.stream().filter(p -> p.has(Planet.Hazard.COLD)).map(p -> place(p.id())).toList();
        // Stage 1-2: fuel refinery (coal or lunar ice), orbital crystallizer (anorthosite, in an orbit: CrystallizerBlockEntity)
        rule("Fuel Refinery", List.of(Need.of(item("fuel_refinery")), power, new Need(List.of(item(Items.COAL), item("lunar_ice_crystal")))),
            item("fuel_canister"));
        rule("Orbital Crystallizer", List.of(Need.of(item("orbital_crystallizer")), power, Need.of(item("anorthosite")), new Need(orbits)),
            item("photonic_crystal"));
        // Stage 3: Mars atmospheric processor (ice or water -> fuel, only on Mars)
        rule("Atmospheric Processor on Mars", List.of(Need.of(item("atmospheric_processor")), power, Need.of(place("mars")),
            new Need(List.of(item("lunar_ice_crystal"), item("water_canister")))), item("fuel_canister"));
        // Stage 4: Titan methane harvester, asteroid drill (raw iridium from iridium ore)
        rule("Methane Harvester on Titan", List.of(Need.of(item("methane_harvester")), power, Need.of(place("titan"))), item("fuel_canister"));
        rule("Asteroid Drill in the belt", List.of(Need.of(item("asteroid_drill")), power, Need.of(place("asteroid_belt"))), item("raw_iridium"));
        // Stage 5 industry (IndustryMachine): arc furnace, regolith processor, atmospheric collector, cryo condenser
        rule("Arc Furnace (iridium)", List.of(Need.of(item("arc_furnace")), power, Need.of(item("iridium_ingot"))), item("conductive_alloy"));
        rule("Arc Furnace (impact glass)", List.of(Need.of(item("arc_furnace")), power, Need.of(item("impact_glass"))), item("photovoltaic_wafer"));
        rule("Regolith Processor", List.of(Need.of(item("regolith_processor")), power, Need.of(item("lunar_regolith"))), item("raw_ilmenite"));
        rule("Atmospheric Collector (Venus/Titan)", List.of(Need.of(item("atmospheric_collector")), power,
            new Need(List.of(place("venus"), place("titan")))), item("advanced_polymer"));
        rule("Atmospheric Collector (Venus: sulfur)", List.of(Need.of(item("atmospheric_collector")), power, Need.of(place("venus"))), item("sulfur"));
        rule("Cryo Condenser (cold world)", List.of(Need.of(item("cryo_condenser")), power, new Need(cold), Need.of(item("conductive_alloy"))),
            item("superconductor"));
        // Stage 6: Ferrus deep drill (on a lode), Glacius deep cryo plant, nebula gas collector (Ember Nebula only, sample
        // canisters), Horizon Array (Erebus, photonic crystals)
        rule("Deep Drill on Ferrus", List.of(Need.of(item("deep_drill")), power, Need.of(place("ferrus"))), item("raw_ferrite"));
        rule("Deep Cryo Plant on Glacius", List.of(Need.of(item("deep_cryo_plant")), power, Need.of(place("glacius")), Need.of(item("cryo_crystal"))),
            item("cryogenic_core"));
        rule("Deep Cryo Plant on Glacius (alloy)", List.of(Need.of(item("deep_cryo_plant")), power, Need.of(place("glacius")),
            Need.of(item("conductive_alloy"))), item("superconductor"));
        rule("Nebula Gas Collector", List.of(Need.of(item("nebula_gas_collector")), power, Need.of(place("ember_nebula")),
            Need.of(item("sample_canister"))), item("nebular_gas"));
        // Stage 7C: the Orbital Collector's catch, orbit by orbit (OrbitalCollector.CATCHES)
        for (var c : com.starhaven.planetary.OrbitalCollector.CATCHES) {
            rule("Orbital Collector in " + c.place(), List.of(Need.of(item("orbital_collector")), power, Need.of(place(c.place()))),
                item(c.item().get()));
        }
        // a placed vehicle packs into its crate (VehicleMenu "pack"): kit -> vehicle -> crate
        rule("pack the rover", all(item("pathfinder_rover_kit")), item("packed_rover"));
        rule("pack the exosuit", all(item("strider_exosuit_kit")), item("packed_exosuit"));
        rule("pack the submersible", all(item("selkie_submersible_kit")), item("packed_submersible"));
        rule("Horizon Array at Erebus", List.of(Need.of(item("horizon_array")), power, Need.of(place("erebus_black_hole")),
            Need.of(item("photonic_crystal"))), item("singularity_dataset"));
    }
}
