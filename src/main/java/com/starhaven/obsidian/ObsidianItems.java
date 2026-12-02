package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import com.starhaven.item.SuitModuleItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Items of the Obsidian system: block items, the three worlds' refined materials and components (meant for the late
 * projects of Stage 6: flagship hulls, big storage, fusion propulsion — and useful now), the Radiant Heat Shield suit
 * module and the three research samples from the salvage sites.
 */
public final class ObsidianItems {

    /** Creative tab order (the "Starhaven: Obsidian" tab). */
    static final List<Item> TAB = new ArrayList<>();

    // terrain, resources and plants
    public static final Item RUST_SAND = block(ObsidianBlocks.RUST_SAND);
    public static final Item FERRUS_ROCK = block(ObsidianBlocks.FERRUS_ROCK);
    public static final Item IRONSTONE = block(ObsidianBlocks.IRONSTONE);
    public static final Item MAGNETITE = block(ObsidianBlocks.MAGNETITE);
    public static final Item FERRITE_ORE = block(ObsidianBlocks.FERRITE_ORE);
    public static final Item FERRUS_LODE = block(ObsidianBlocks.FERRUS_LODE);
    public static final Item METAL_LICHEN = block(ObsidianBlocks.METAL_LICHEN);
    public static final Item RUSTCAP = block(ObsidianBlocks.RUSTCAP);
    public static final Item WIREWEED = block(ObsidianBlocks.WIREWEED);
    public static final Item TEMPEST_TURF = block(ObsidianBlocks.TEMPEST_TURF);
    public static final Item TEMPEST_STONE = block(ObsidianBlocks.TEMPEST_STONE);
    public static final Item SPIRE_ROCK = block(ObsidianBlocks.SPIRE_ROCK);
    public static final Item FULGURITE = block(ObsidianBlocks.FULGURITE);
    public static final Item STORM_GRASS = block(ObsidianBlocks.STORM_GRASS);
    public static final Item STATIC_BLOOM = block(ObsidianBlocks.STATIC_BLOOM);
    public static final Item ION_REED = block(ObsidianBlocks.ION_REED);
    public static final Item INFERNUM_BASALT = block(ObsidianBlocks.INFERNUM_BASALT);
    public static final Item PYROCLAST = block(ObsidianBlocks.PYROCLAST);
    public static final Item INFERNITE_ORE = block(ObsidianBlocks.INFERNITE_ORE);
    public static final Item PYRE_CAP = block(ObsidianBlocks.PYRE_CAP);
    public static final Item GLASS_THORN = block(ObsidianBlocks.GLASS_THORN);
    public static final Item THERMAL_BLOOM = block(ObsidianBlocks.THERMAL_BLOOM);

    // construction and machines
    public static final Item FERRITE_PLATING = block(ObsidianBlocks.FERRITE_PLATING);
    public static final Item DEEP_DRILL = block(ObsidianBlocks.DEEP_DRILL);
    public static final Item LIGHTNING_HARVESTER = block(ObsidianBlocks.LIGHTNING_HARVESTER);
    public static final Item STORM_CAPACITOR = block(ObsidianBlocks.STORM_CAPACITOR);
    public static final Item FISSURE_TAP = block(ObsidianBlocks.FISSURE_TAP);

    // Ferrus: structural alloy
    public static final Item RAW_FERRITE = simple("raw_ferrite", new Item.Properties());
    public static final Item FERRITE_INGOT = simple("ferrite_ingot", new Item.Properties());
    // Tempest: conductors and storage
    public static final Item FULGURITE_SHARD = simple("fulgurite_shard", new Item.Properties());
    public static final Item ARC_COIL = simple("arc_coil", new Item.Properties());
    public static final Item STORM_CELL = simple("storm_cell", new Item.Properties().rarity(Rarity.UNCOMMON));
    // Infernum: refractory metal and propulsion
    public static final Item RAW_INFERNITE = simple("raw_infernite", new Item.Properties());
    public static final Item INFERNITE_INGOT = simple("infernite_ingot", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item THERMAL_NOZZLE = simple("thermal_nozzle", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Suit module: reflects the radiant heat of Infernum's fissures and lava (see {@link InfernumHeat}). */
    public static final Item SUIT_RADIANT_SHIELD = register("suit_radiant_shield",
        new SuitModuleItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // research samples (one in every salvage site's recorder)
    public static final Item MINING_RIG_LOG = simple("mining_rig_log", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item STORM_STATION_LOG = simple("storm_station_log", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item THERMAL_PROBE_CORE = simple("thermal_probe_core", new Item.Properties().rarity(Rarity.UNCOMMON));

    private ObsidianItems() {}

    static void init() {}

    private static Item simple(String name, Item.Properties p) {
        return register(name, new HintItem(name, p));
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }
}
