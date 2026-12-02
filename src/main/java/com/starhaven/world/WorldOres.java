package com.starhaven.world;

import com.starhaven.Starhaven;
import com.starhaven.halcyon.HalcyonBlocks;
import com.starhaven.item.HintBlockItem;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Everyday-resource ores of the Starhaven worlds: each world has one or two ore blocks set in its own host stone that
 * drop the ordinary vanilla item (raw iron, raw copper, raw gold, redstone, lapis, coal, diamond, emerald), so a trip
 * there is useful for ordinary resources too. Strength and sound follow the host (ore = host hardness + 1.5, like
 * stone and its ores); experience and tool tiers follow vanilla (tags in data/minecraft/tags/block). Loot tables,
 * tags, recipes and world generation are data, written by tools/data/generate_ore_data.py and the world generators
 * from the table in tools/data/vanilla_ores.py. Ids are a contract: never rename.
 */
public final class WorldOres {

    /** The vanilla minerals, with the item an ore drops without silk touch and vanilla's experience. */
    public enum Mineral {
        IRON(Items.RAW_IRON, ConstantInt.of(0), false),
        COPPER(Items.RAW_COPPER, ConstantInt.of(0), false),
        GOLD(Items.RAW_GOLD, ConstantInt.of(0), true),
        REDSTONE(Items.REDSTONE, UniformInt.of(1, 5), true),
        LAPIS(Items.LAPIS_LAZULI, UniformInt.of(2, 5), false),
        COAL(Items.COAL, UniformInt.of(0, 2), false),
        DIAMOND(Items.DIAMOND, UniformInt.of(3, 7), true),
        EMERALD(Items.EMERALD, UniformInt.of(3, 7), true);

        public final Item drop;
        public final IntProvider xp;
        /** Needs an iron pickaxe (otherwise stone, or any pickaxe for coal). */
        public final boolean needsIron;

        Mineral(Item drop, IntProvider xp, boolean needsIron) {
            this.drop = drop;
            this.xp = xp;
            this.needsIron = needsIron;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** One ore: its world (dimension id), block, mineral and the host stone it generates in and looks like. */
    public record Ore(String world, String id, Mineral mineral, Block host, Block block, Item item, boolean halcyon) {}

    private static final List<Ore> ALL = new ArrayList<>();
    public static final List<Ore> ORES = Collections.unmodifiableList(ALL);

    static {
        ore("moon", "moon", Mineral.IRON, ModBlocks.LUNAR_ROCK);
        ore("moon", "moon", Mineral.COPPER, ModBlocks.LUNAR_ROCK);
        ore("mars", "mars", Mineral.COPPER, ModBlocks.MARS_ROCK);
        ore("mars", "mars", Mineral.REDSTONE, ModBlocks.MARS_ROCK);
        ore("mercury", "mercury", Mineral.GOLD, ModBlocks.MERCURY_ROCK);
        ore("mercury", "mercury", Mineral.IRON, ModBlocks.MERCURY_ROCK);
        ore("venus", "venus", Mineral.GOLD, ModBlocks.VENUS_BASALT);
        ore("venus", "venus", Mineral.REDSTONE, ModBlocks.VENUS_BASALT);
        // the belt: diamonds in the dark carbonaceous rock, gold in the nickel-iron of the metallic asteroids
        ore("asteroid_belt", "asteroid", Mineral.DIAMOND, ModBlocks.ASTEROID_ROCK);
        ore("asteroid_belt", "asteroid", Mineral.GOLD, ModBlocks.METALLIC_ASTEROID);
        ore("europa", "europa", Mineral.LAPIS, ModBlocks.VENT_ROCK);
        ore("europa", "europa", Mineral.COPPER, ModBlocks.VENT_ROCK);
        ore("titan", "titan", Mineral.COAL, ModBlocks.TITAN_BEDROCK_ICE);
        ore("enceladus", "enceladus", Mineral.EMERALD, ModBlocks.ENCELADUS_ICE);
        ore("viridia", "viridia", Mineral.COAL, HalcyonBlocks.VIRIDIA_STONE);
        ore("viridia", "viridia", Mineral.EMERALD, HalcyonBlocks.VIRIDIA_STONE);
        ore("neridia", "neridia", Mineral.LAPIS, HalcyonBlocks.NERIDIA_BASALT);
        ore("neridia", "neridia", Mineral.COPPER, HalcyonBlocks.NERIDIA_BASALT);
        ore("aetheris", "aetheris", Mineral.DIAMOND, HalcyonBlocks.SKYSTONE);
        ore("vulkar", "vulkar", Mineral.GOLD, HalcyonBlocks.VULKAR_BASALT);
        ore("vulkar", "vulkar", Mineral.REDSTONE, HalcyonBlocks.VULKAR_BASALT);
        // Stage 6E: the Elysian worlds
        ore("zephyria", "zephyria", Mineral.COAL, com.starhaven.elysian.ElysianBlocks.ZEPHYR_STONE);
        ore("zephyria", "zephyria", Mineral.COPPER, com.starhaven.elysian.ElysianBlocks.ZEPHYR_STONE);
        ore("aurora", "aurora", Mineral.EMERALD, com.starhaven.elysian.ElysianBlocks.AURORA_STONE);
        ore("aurora", "aurora", Mineral.LAPIS, com.starhaven.elysian.ElysianBlocks.AURORA_STONE);
        ore("pelagia", "pelagia", Mineral.COPPER, com.starhaven.elysian.ElysianBlocks.PELAGIA_TUFF);
        ore("pelagia", "pelagia", Mineral.GOLD, com.starhaven.elysian.ElysianBlocks.PELAGIA_TUFF);
        // ---- Stage 6F: the Obsidian system (tab "starhaven:obsidian") ----
        ore("ferrus", "ferrus", Mineral.IRON, com.starhaven.obsidian.ObsidianBlocks.FERRUS_ROCK);
        ore("ferrus", "ferrus", Mineral.COPPER, com.starhaven.obsidian.ObsidianBlocks.FERRUS_ROCK);
        ore("ferrus", "ferrus", Mineral.GOLD, com.starhaven.obsidian.ObsidianBlocks.FERRUS_ROCK);
        ore("tempest", "tempest", Mineral.REDSTONE, com.starhaven.obsidian.ObsidianBlocks.TEMPEST_STONE);
        ore("tempest", "tempest", Mineral.COPPER, com.starhaven.obsidian.ObsidianBlocks.TEMPEST_STONE);
        ore("infernum", "infernum", Mineral.GOLD, com.starhaven.obsidian.ObsidianBlocks.INFERNUM_BASALT);
        ore("infernum", "infernum", Mineral.DIAMOND, com.starhaven.obsidian.ObsidianBlocks.INFERNUM_BASALT);
        ore("infernum", "infernum", Mineral.REDSTONE, com.starhaven.obsidian.ObsidianBlocks.INFERNUM_BASALT);
        // Stage 6G: Nyx (creative tab starhaven:nyx, see NyxContent)
        ore("noctis", "noctis", Mineral.LAPIS, com.starhaven.nyx.NyxBlocks.NOCTIS_STONE);
        ore("noctis", "noctis", Mineral.COAL, com.starhaven.nyx.NyxBlocks.NOCTIS_STONE);
        ore("glacius", "glacius", Mineral.IRON, com.starhaven.nyx.NyxBlocks.GLACIUS_ROCK);
        ore("glacius", "glacius", Mineral.EMERALD, com.starhaven.nyx.NyxBlocks.GLACIUS_ROCK);
        ore("umbra", "umbra", Mineral.DIAMOND, com.starhaven.nyx.NyxBlocks.UMBRA_STONE);
        ore("umbra", "umbra", Mineral.REDSTONE, com.starhaven.nyx.NyxBlocks.UMBRA_STONE);
    }

    private WorldOres() {}

    private static void ore(String world, String prefix, Mineral mineral, Block host) {
        String id = prefix + "_" + mineral.id() + "_ore";
        BlockBehaviour.Properties props = BlockBehaviour.Properties.of()
            .mapColor(host.defaultMapColor())
            .strength(host.defaultDestroyTime() + 1.5f, 3.0f)
            .requiresCorrectToolForDrops()
            .sound(host.defaultBlockState().getSoundType())
            .instrument(NoteBlockInstrument.BASEDRUM);
        Block block = Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(id), new DropExperienceBlock(mineral.xp, props));
        Item item = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(id), new HintBlockItem(block, id, new Item.Properties()));
        boolean halcyon = BuiltInRegistries.BLOCK.getKey(host).getPath().matches("viridia_.*|neridia_.*|skystone|vulkar_.*");
        ALL.add(new Ore(world, id, mineral, host, block, item, halcyon));
    }

    /**
     * The creative tab of an ore: the tab named after its star system when that system has one (Halcyon; Stage 6:
     * Obsidian...), otherwise the main tab.
     */
    public static String tab(Ore ore) {
        if (ore.halcyon()) return "halcyon";
        String system = Planets.byId(ore.world()).map(Planet::system).orElse("");
        return OWN_TABS.contains(system) ? system : "main";
    }

    /** Star systems with their own creative tab (each registers it as {@code starhaven:<system>}). */
    private static final java.util.Set<String> OWN_TABS = java.util.Set.of("halcyon", "elysian", "obsidian", "nyx");   // Stage 6G: + nyx

    /** Registers the creative tab entries (each ore beside its host stone). Called once, after the systems' content. */
    public static void init() {
        for (String name : java.util.stream.Stream.concat(java.util.stream.Stream.of("main"), OWN_TABS.stream()).toList()) {
            ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id(name));
            ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> {
                for (int i = ORES.size() - 1; i >= 0; i--) {      // backwards: each world's ores stay in table order
                    Ore ore = ORES.get(i);
                    if (tab(ore).equals(name)) entries.addAfter(ore.host().asItem(), ore.item());
                }
            });
        }
    }

    public static List<Ore> of(String world) {
        return ORES.stream().filter(o -> o.world().equals(world)).toList();
    }
}
