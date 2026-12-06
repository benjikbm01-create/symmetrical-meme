package com.starhaven.test;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.starhaven.Starhaven;
import com.starhaven.ancient.RuinLog;
import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.guide.Hints;
import com.starhaven.guide.ProgressHints;
import com.starhaven.registry.ModAttachments;
import com.starhaven.science.Research;
import com.starhaven.wildlife.DiscoveryLog;
import com.starhaven.wildlife.Landforms;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Stage 7I — progression and usability: every recipe can be learned, the advancement tree is sound and covers every
 * Stage 7 system, the 7I tags match the game's own lists, ruins are logged without giving away where they are, and the
 * first-time hints and progress advancements fire.
 */
public class ProgressionUsabilityGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    // ------------------------------------------------------------------ recipes

    /**
     * Every Starhaven recipe with a recipe book (crafting, furnaces, stonecutter) is taught by an advancement whose
     * criteria can all be met: each requirement group has a criterion that is not "impossible" and not just "already
     * knows the recipe", and an inventory criterion names one of the recipe's own ingredients (so the recipe appears
     * when it becomes relevant). The suit sealing (Smithing Table, special) has no book and is exempt.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyRecipeHasAnUnlockPath(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        Map<ResourceLocation, List<AdvancementHolder>> teachers = new HashMap<>();
        for (AdvancementHolder a : server.getAdvancements().getAllAdvancements()) {
            for (ResourceLocation r : a.value().rewards().recipes()) teachers.computeIfAbsent(r, k -> new ArrayList<>()).add(a);
        }
        List<String> problems = new ArrayList<>();
        int checked = 0;
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(Starhaven.MOD_ID)) continue;
            Recipe<?> recipe = holder.value();
            if (recipe.isSpecial() || recipe instanceof SmithingRecipe) continue;
            checked++;
            List<AdvancementHolder> by = teachers.getOrDefault(holder.id(), List.of());
            if (by.isEmpty()) {
                problems.add(holder.id() + ": no advancement teaches it");
                continue;
            }
            if (by.stream().noneMatch(a -> learnable(a, recipe))) problems.add(holder.id() + ": no reachable, relevant unlock in " + by.stream().map(AdvancementHolder::id).toList());
        }
        Starhaven.LOG.info("[gametest] recipe unlocks: {} Starhaven recipes with a book checked, {} problems", checked, problems.size());
        check(checked > 100, "only " + checked + " recipes found");
        check(problems.isEmpty(), "recipes the player cannot learn: " + problems);
        h.succeed();
    }

    private static boolean learnable(AdvancementHolder a, Recipe<?> recipe) {
        var criteria = a.value().criteria();
        for (List<String> group : a.value().requirements().requirements()) {
            boolean any = false;
            for (String name : group) {
                Criterion<?> c = criteria.get(name);
                if (c == null || c.trigger() == CriteriaTriggers.IMPOSSIBLE || c.trigger() == CriteriaTriggers.RECIPE_UNLOCKED) continue;
                if (c.triggerInstance() instanceof InventoryChangeTrigger.TriggerInstance inv && !relevant(inv, recipe)) continue;
                any = true;
                break;
            }
            if (!any) return false;
        }
        return true;
    }

    private static boolean relevant(InventoryChangeTrigger.TriggerInstance inv, Recipe<?> recipe) {
        for (ItemPredicate p : inv.items()) {
            for (Ingredient ing : recipe.getIngredients()) {
                for (ItemStack s : ing.getItems()) if (p.test(s)) return true;
            }
        }
        return false;
    }

    /** Holding the ingredient really puts the recipe in the recipe book (the vanilla inventory trigger, end to end). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void pickingUpAnIngredientTeachesTheRecipe(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        ResourceLocation glass = Starhaven.id("glass_from_mars_dust"), fabricator = Starhaven.id("fabricator");
        check(!p.getRecipeBook().contains(glass), "a new player does not know the Martian glass recipe");
        give(p, new ItemStack(com.starhaven.registry.ModItems.MARS_DUST));
        give(p, new ItemStack(net.minecraft.world.item.Items.IRON_INGOT));
        check(p.getRecipeBook().contains(glass), "Mars dust teaches glass from Mars dust");
        check(p.getRecipeBook().contains(fabricator), "an iron ingot teaches the Fabricator (the first Starhaven recipe)");
        leave(p);
        h.succeed();
    }

    /** Every Fabricator blueprint's lock is a discovery, a research or another piece of knowledge the game can give. */
    @GameTest(template = EMPTY_STRUCTURE)
    public void fabricatorBlueprintsCanBeLearned(GameTestHelper h) {
        Set<String> learnable = new HashSet<>();
        for (Discovery d : Discoveries.ALL) learnable.add(d.id());
        for (Research r : Research.values()) learnable.add(r.id());
        for (var t : com.starhaven.galaxy.SurveyTargets.all()) learnable.add(t.result());
        for (var pr : com.starhaven.infra.Projects.ALL) learnable.add(pr.reward());
        learnable.add(com.starhaven.science.Observatory.EARTH);
        learnable.add(com.starhaven.science.Observatory.MOON);
        learnable.add(com.starhaven.capstone.InterstellarNavArray.ROUTE);
        List<String> locked = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            check(ids.add(r.id()), "Fabricator blueprint id used twice: " + r.id());
            if (r.requiresDiscovery() != null && !learnable.contains(r.requiresDiscovery())) locked.add(r.id() + " <- " + r.requiresDiscovery());
        }
        // the Galley's recipes need nothing to be learned: every dish is listed, the Galley itself is a crafting recipe
        check(h.getLevel().getServer().getRecipeManager().byKey(Starhaven.id("galley")).isPresent(), "the Galley has a crafting recipe");
        check(locked.isEmpty(), "blueprints locked behind something nobody can learn: " + locked);
        h.succeed();
    }

    // ------------------------------------------------------------------ advancements

    /** Advancements of the Stage 7 systems: each system points the player at least once (7I audit). */
    private static final Map<String, List<String>> STAGE7 = new LinkedHashMap<>();
    static {
        STAGE7.put("7C planetary purposes", List.of("orbital_catch", "orbital_survey", "landform_survey"));
        STAGE7.put("7D equipment", List.of("planetary_equipment"));
        STAGE7.put("7E ancient exploration", List.of("ancient/discover", "ancient/solve_puzzle", "ancient/reliquary", "ancient/vault",
            "ancient/orbital_fragment", "ancient/surveyor", "ancient/defeat_guardian"));
        STAGE7.put("7F wildlife, farming, cooking", List.of("alien_farming", "galley_meal", "wild_potion", "discovery_log"));
        STAGE7.put("7G automation", List.of("automation"));
        STAGE7.put("7H habitats", List.of("hand_built_room", "room_purpose", "weathered_solar_flare", "weathered_meteor_shower"));
        STAGE7.put("7K spacecraft movement", List.of("pad_established", "pad_trip", "orbital_reposition"));
    }

    /**
     * Every Starhaven advancement file is loaded and placed in the tree (a missing parent drops it); every one with a
     * display descends from {@code starhaven:root} (one tab); recipe unlocks hang under {@code minecraft:recipes/root};
     * no criterion is unreachable: an "impossible" criterion only where common code grants that id (named in the source,
     * literally or as a prefix + a named suffix), and every tag a criterion reads exists and is not empty.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void advancementTreeIsSound(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        var manager = server.getAdvancements();
        List<String> problems = new ArrayList<>();
        // 1. every file loaded and in the tree
        Set<ResourceLocation> files = new TreeSet<>();
        for (ResourceLocation f : server.getResourceManager().listResources("advancement", id -> id.getPath().endsWith(".json")).keySet()) {
            if (!f.getNamespace().equals(Starhaven.MOD_ID)) continue;
            files.add(Starhaven.id(f.getPath().substring("advancement/".length(), f.getPath().length() - ".json".length())));
        }
        for (ResourceLocation id : files) {
            if (manager.get(id) == null) problems.add(id + ": file not loaded");
            else if (manager.tree().get(id) == null) problems.add(id + ": not in the tree (missing parent?)");
        }
        // 2. parents and roots
        Set<String> literals = codeLiterals(problems);
        Set<String> prefixes = new HashSet<>();
        for (String l : literals) if (l.startsWith("+")) prefixes.add(l.substring(1));
        int displayed = 0, recipeBook = 0, granted = 0;
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        for (ResourceLocation id : files) {
            AdvancementHolder a = manager.get(id);
            if (a == null) continue;
            Optional<ResourceLocation> parent = a.value().parent();
            if (parent.isPresent() && manager.get(parent.get()) == null) problems.add(id + ": parent " + parent.get() + " does not exist");
            ResourceLocation root = id;
            Set<ResourceLocation> seen = new HashSet<>();
            while (manager.get(root) != null && manager.get(root).value().parent().isPresent()) {
                if (!seen.add(root)) {
                    problems.add(id + ": parent cycle");
                    break;
                }
                root = manager.get(root).value().parent().get();
            }
            if (a.value().display().isPresent()) {
                displayed++;
                if (!root.equals(Starhaven.id("root"))) problems.add(id + ": shown, but its tree starts at " + root + " (not starhaven:root)");
            } else if (!a.value().rewards().recipes().isEmpty()) {
                recipeBook++;
                if (!root.equals(ResourceLocation.withDefaultNamespace("recipes/root"))) problems.add(id + ": recipe unlock outside recipes/root");
            } else {
                problems.add(id + ": neither shown nor teaching recipes");
            }
            // 3. criteria
            for (var e : a.value().criteria().entrySet()) {
                Criterion<?> c = e.getValue();
                if (c.trigger() == CriteriaTriggers.IMPOSSIBLE) {
                    granted++;
                    if (!grantedByCode(id.getPath(), literals, prefixes)) problems.add(id + ": criterion '" + e.getKey() + "' is impossible and no code grants " + id.getPath());
                    continue;
                }
                JsonElement json = Criterion.CODEC.encodeStart(ops, c).result().orElse(null);
                if (json == null) {
                    problems.add(id + ": criterion '" + e.getKey() + "' does not encode");
                    continue;
                }
                Matcher m = TAG.matcher(json.toString());
                while (m.find()) {
                    ResourceLocation tag = ResourceLocation.parse(m.group(1));
                    if (tagSize(server, tag) == 0) problems.add(id + ": criterion '" + e.getKey() + "' reads #" + tag + ", missing or empty");
                }
            }
        }
        // 4. every Stage 7 system has its advancements
        for (var e : STAGE7.entrySet()) {
            for (String a : e.getValue()) if (manager.get(Starhaven.id(a)) == null) problems.add(e.getKey() + ": advancement " + a + " missing");
        }
        Starhaven.LOG.info("[gametest] advancements: {} files, {} shown, {} recipe unlocks, {} granted by code; problems {}",
            files.size(), displayed, recipeBook, granted, problems);
        check(problems.isEmpty(), "advancement problems: " + problems);
        h.succeed();
    }

    private static final Pattern TAG = Pattern.compile("\"#([a-z0-9_.-]+:[a-z0-9_./-]+)\"");
    private static final Pattern LITERAL = Pattern.compile("\"([a-z0-9_/]+)\"(\\s*\\+)?");

    /** The size of a tag in whichever registry has it (items, blocks, entities, structures, biomes). */
    private static int tagSize(MinecraftServer server, ResourceLocation tag) {
        int n = 0;
        n += BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, tag)).map(s -> s.size()).orElse(0);
        n += BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK, tag)).map(s -> s.size()).orElse(0);
        n += BuiltInRegistries.ENTITY_TYPE.getTag(TagKey.create(Registries.ENTITY_TYPE, tag)).map(s -> s.size()).orElse(0);
        n += server.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(TagKey.create(Registries.STRUCTURE, tag)).map(s -> s.size()).orElse(0);
        n += server.registryAccess().registryOrThrow(Registries.BIOME).getTag(TagKey.create(Registries.BIOME, tag)).map(s -> s.size()).orElse(0);
        return n;
    }

    /**
     * Every string literal of the common (non-client) source; a literal followed by {@code +} is also recorded as
     * "+prefix" (an id built from it, e.g. {@code "obsidian_" + id}). The GameTest runs in build/gametest of the
     * project, so the source is found by walking up from the working directory.
     */
    private static Set<String> codeLiterals(List<String> problems) {
        Path dir = Path.of("").toAbsolutePath();
        Path src = null;
        for (Path d = dir; d != null; d = d.getParent()) {
            if (Files.isDirectory(d.resolve("src/main/java/com/starhaven"))) {
                src = d.resolve("src/main/java/com/starhaven");
                break;
            }
        }
        Set<String> out = new HashSet<>();
        if (src == null) {
            problems.add("source tree not found from " + dir + " (needed to check code-granted advancements)");
            return out;
        }
        Path client = src.resolve("client");
        try (Stream<Path> files = Files.walk(src)) {
            for (Path f : files.filter(f -> f.toString().endsWith(".java") && !f.startsWith(client)).toList()) {
                Matcher m = LITERAL.matcher(Files.readString(f, StandardCharsets.UTF_8));
                while (m.find()) {
                    out.add(m.group(1));
                    if (m.group(2) != null) out.add("+" + m.group(1));
                }
            }
        } catch (IOException e) {
            problems.add("reading the source: " + e);
        }
        return out;
    }

    private static boolean grantedByCode(String id, Set<String> literals, Set<String> prefixes) {
        if (literals.contains(id)) return true;
        for (String p : prefixes) if (id.startsWith(p) && literals.contains(id.substring(p.length()))) return true;
        return false;
    }

    /** The 7I tags and lists the generator wrote match the game's own lists (so they cannot drift). */
    @GameTest(template = EMPTY_STRUCTURE)
    public void progressionTagsMatchTheGame(GameTestHelper h) {
        MinecraftServer server = h.getLevel().getServer();
        // alien plants planted at home = the Discovery Log's plant list
        Set<Item> tag = new HashSet<>();
        BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, Starhaven.id("alien_plantables"))).ifPresent(s -> s.forEach(x -> tag.add(x.value())));
        Set<Item> log = new HashSet<>(DiscoveryLog.plantItems().keySet());
        check(tag.equals(log), "#starhaven:alien_plantables differs from the log's plants: extra " + diff(tag, log) + ", missing " + diff(log, tag));
        // equipment advancement = every equipment family item (not the Suit Seal Kit, which is a Fabricator part)
        AdvancementHolder eq = server.getAdvancements().get(Starhaven.id("planetary_equipment"));
        check(eq != null, "planetary_equipment loaded");
        for (Item i : com.starhaven.equipment.EquipmentItems.all()) {
            if (i == com.starhaven.equipment.EquipmentItems.SUIT_SEAL_KIT) continue;
            boolean matched = eq.value().criteria().values().stream().anyMatch(c -> c.triggerInstance() instanceof InventoryChangeTrigger.TriggerInstance t
                && t.items().stream().anyMatch(p -> p.test(new ItemStack(i))));
            check(matched, "planetary_equipment does not count " + BuiltInRegistries.ITEM.getKey(i));
        }
        // ruin tiers: every ruin structure has a tier and a world; the vault/orbital tags hold exactly those tiers
        var structures = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        int ruins = 0;
        for (var e : structures.entrySet()) {
            if (!(e.getValue() instanceof com.starhaven.ancient.ruin.RuinStructure)) continue;
            ruins++;
            String path = e.getKey().location().getPath();
            RuinLog.Tier t = RuinLog.tier(path);
            check(t != null, "ruin " + path + " has no tier");
            check(Planets.byId(RuinLog.world(path)).isPresent(), "ruin " + path + " world " + RuinLog.world(path));
            for (String tier : List.of("vault", "orbital")) {
                boolean in = structures.getHolderOrThrow(e.getKey()).is(TagKey.create(Registries.STRUCTURE, Starhaven.id("ruins/" + tier)));
                check(in == t.key().equals(tier), "ruin " + path + " in #starhaven:ruins/" + tier + ": " + in);
            }
        }
        check(ruins >= 40, "ruin structures: " + ruins);
        // every hint has its text and is listed once
        check(new HashSet<>(Hints.ALL).size() == Hints.ALL.size(), "a hint is listed twice");
        Language lang = Language.getInstance();
        for (String hint : Hints.ALL) {
            check(lang.has("hint.starhaven." + hint + ".title") && lang.has("hint.starhaven." + hint + ".text"), "hint text of " + hint);
        }
        h.succeed();
    }

    private static <T> Set<String> diff(Set<T> a, Set<T> b) {
        Set<String> out = new TreeSet<>();
        for (T x : a) if (!b.contains(x)) out.add(String.valueOf(x instanceof Item i ? BuiltInRegistries.ITEM.getKey(i) : x));
        return out;
    }

    // ------------------------------------------------------------------ discovery tracking

    /**
     * Walking into ruins records the tier once; the Discovery Log's Ruins page lists found tiers with the worlds they
     * were found on, and in the completionist view the missing tiers as "???" with no world, no planet name and no
     * hint where. Five worlds grant ancient/surveyor.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void ruinsAreLoggedWithoutLocations(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        check(DiscoveryLog.entries(p, DiscoveryLog.Category.RUINS, false).isEmpty(), "a new player has found no ruins");
        check(RuinLog.entered(p, Starhaven.id("ruin_small_moon")), "the first small Moon ruin is recorded");
        check(!RuinLog.entered(p, Starhaven.id("ruin_small_moon")), "only once");
        check(!RuinLog.entered(p, Starhaven.id("not_a_ruin")) && !RuinLog.entered(p, ResourceLocation.withDefaultNamespace("ruin_small_moon")),
            "other structures are ignored");
        var found = DiscoveryLog.entries(p, DiscoveryLog.Category.RUINS, false);
        check(found.size() == 1 && found.get(0).state() == DiscoveryLog.State.KNOWN && found.get(0).id().equals("ruin_small"), "one tier found: " + found);
        String moon = Planets.MOON.displayName().getString();
        check(found.get(0).text().getString().contains(moon), "the entry names the world it was found on: " + found.get(0).text().getString());
        var all = DiscoveryLog.entries(p, DiscoveryLog.Category.RUINS, true);
        check(all.size() == RuinLog.Tier.values().length, "every tier listed in the completionist view: " + all.size());
        List<String> planetNames = new ArrayList<>();
        for (var pl : Planets.ALL) planetNames.add(pl.displayName().getString());
        for (var e : all) {
            if (e.state() != DiscoveryLog.State.UNKNOWN) continue;
            check(e.world().isEmpty() && e.icon().isEmpty(), "a missing tier carries no world or icon: " + e.id());
            String text = e.title().getString() + " " + e.text().getString();
            for (String name : planetNames) check(!text.contains(name), "a missing tier names a world (" + name + "): " + text);
        }
        int[] progress = DiscoveryLog.progress(p, DiscoveryLog.Category.RUINS);
        check(progress[0] == 1 && progress[1] == RuinLog.Tier.values().length, "progress " + Arrays.toString(progress));
        // five worlds: the surveyor advancement
        var surveyor = p.server.getAdvancements().get(Starhaven.id("ancient/surveyor"));
        for (String s : List.of("ruin_complex_mars", "ruin_small_titan", "ruin_orbital_lunar_orbit")) RuinLog.entered(p, Starhaven.id(s));
        check(!p.getAdvancements().getOrStartProgress(surveyor).isDone(), "four worlds are not five");
        RuinLog.entered(p, Starhaven.id("ruin_vault_noctis"));
        check(p.getAdvancements().getOrStartProgress(surveyor).isDone(), "five worlds grant ancient/surveyor");
        check(DiscoveryLog.entries(p, DiscoveryLog.Category.RUINS, false).size() == 4, "four tiers found");
        leave(p);
        h.succeed();
    }

    // ------------------------------------------------------------------ hints and progress advancements

    /** The 7I hints and advancements fire from what a player really does (inventory, scanning, planting, opening). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void progressHintsAndAdvancementsFire(GameTestHelper h) {
        ServerPlayer p = survivalPlayer(h);
        ServerLevel level = h.getLevel();
        // 7D: a family material in the inventory -> the hint (no item named); a family item -> the advancement
        ProgressHints.inventory(p);
        check(!seen(p, "planetary_equipment"), "no hint without a material");
        give(p, new ItemStack(com.starhaven.registry.ModItems.TITANIUM_INGOT));
        ProgressHints.inventory(p);
        check(seen(p, "planetary_equipment"), "titanium in the inventory shows the equipment hint");
        give(p, new ItemStack(com.starhaven.equipment.EquipmentItems.TITANIUM_PICKAXE));
        check(done(p, "planetary_equipment"), "a family tool grants planetary_equipment");
        // 7F: an alien brewing ingredient -> hint; a Galley dish -> advancement
        give(p, new ItemStack(com.starhaven.wildlife.WildItems.BUOYANT_GEL));
        ProgressHints.inventory(p);
        check(seen(p, "wild_potions"), "buoyant gel shows the brewing hint");
        give(p, new ItemStack(com.starhaven.wildlife.WildItems.GRAZER_STEW));
        check(done(p, "galley_meal"), "a Galley dish grants galley_meal");
        // 7F: planting an alien sapling on Earth (the vanilla placed_block trigger)
        BlockPos ground = h.absolutePos(new BlockPos(1, 1, 1));
        level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(ground.above(), Blocks.AIR.defaultBlockState());
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(com.starhaven.wildlife.WildItems.GLOWWOOD_SAPLING));
        p.getMainHandItem().useOn(new UseOnContext(p, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
        check(level.getBlockState(ground.above()).is(com.starhaven.wildlife.WildBlocks.GLOWWOOD_SAPLING), "the sapling was planted");
        check(done(p, "alien_farming"), "planting an alien sapling on Earth grants alien_farming");
        // 7C: landforms -> hint at the first, "Reading the Land" at the fifth
        for (int i = 0; i < Discoveries.LANDFORM_SURVEY; i++) {
            Discoveries.discover(p, Landforms.DISCOVERIES.get(i));
            check(seen(p, "landforms"), "the landform hint after the first");
            check(done(p, "landform_survey") == (i == Discoveries.LANDFORM_SURVEY - 1), "landform_survey after exactly five, at " + (i + 1));
        }
        // 7G: opening an automation machine (startOpen) -> its hints
        var excavator = new com.starhaven.automation.ExcavatorBlockEntity(ground.above(2),
            com.starhaven.automation.AutomationBlocks.EXCAVATOR.defaultBlockState());
        excavator.startOpen(p);
        check(seen(p, "automation") && seen(p, "excavator") && !seen(p, "auto_fabricator"), "the automation and Excavator hints");
        // 7I: "Field Notes" at 25 log entries
        ProgressHints.log(p);
        check(!done(p, "discovery_log"), "not yet: " + ProgressHints.logEntries(p) + " entries");
        int k = 0;
        for (Item plant : DiscoveryLog.plantItems().keySet()) {
            if (ProgressHints.logEntries(p) >= ProgressHints.LOG_ENTRIES) break;
            Discoveries.unlock(p, DiscoveryLog.foundId(plant));
            k++;
        }
        check(ProgressHints.logEntries(p) >= ProgressHints.LOG_ENTRIES, "enough entries after " + k + " plants");
        ProgressHints.log(p);
        check(done(p, "discovery_log"), "25 entries grant discovery_log");
        leave(p);
        h.succeed();
    }

    // ------------------------------------------------------------------ helpers

    private static boolean seen(ServerPlayer p, String hint) {
        return p.getAttachedOrCreate(ModAttachments.PLAYER).hasSeenHint(hint);
    }

    private static boolean done(ServerPlayer p, String advancement) {
        AdvancementHolder a = p.server.getAdvancements().get(Starhaven.id(advancement));
        check(a != null, "advancement " + advancement + " exists");
        return p.getAdvancements().getOrStartProgress(a).isDone();
    }

    /** Puts a stack in the inventory and lets the menu report it (the vanilla inventory_changed path). */
    private static void give(ServerPlayer p, ItemStack stack) {
        p.getInventory().add(stack);
        p.inventoryMenu.broadcastChanges();
    }

    private static ServerPlayer survivalPlayer(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "progress-test"), false);
        ServerPlayer p = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault()) {
            @Override
            public boolean isSpectator() {
                return false;
            }

            @Override
            public boolean isCreative() {
                return false;
            }
        };
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, p, cookie);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        return p;
    }

    private static void leave(ServerPlayer p) {
        p.server.getPlayerList().remove(p);
    }
}
