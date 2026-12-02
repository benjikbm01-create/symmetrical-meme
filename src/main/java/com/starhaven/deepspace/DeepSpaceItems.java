package com.starhaven.deepspace;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Items of the deep-space places (Stage 6H): the block items of the wreck materials and machines, the research samples
 * salvaged from the sites, and the nebular gas. Ids are a contract (docs/STAGE6_DEEPSPACE.md).
 */
public final class DeepSpaceItems {

    static final List<Item> TAB = new ArrayList<>();

    public static final Item DERELICT_HULL = block(DeepSpaceBlocks.DERELICT_HULL);
    public static final Item SCORCHED_HULL = block(DeepSpaceBlocks.SCORCHED_HULL);
    public static final Item LIVERY_HULL = block(DeepSpaceBlocks.LIVERY_HULL);
    public static final Item RUSTED_GRATING = block(DeepSpaceBlocks.RUSTED_GRATING);
    public static final Item CRACKED_VIEWPORT = block(DeepSpaceBlocks.CRACKED_VIEWPORT);
    public static final Item EMERGENCY_LIGHT = block(DeepSpaceBlocks.EMERGENCY_LIGHT);
    public static final Item DEAD_CONSOLE = block(DeepSpaceBlocks.DEAD_CONSOLE);
    public static final Item BROKEN_MACHINERY = block(DeepSpaceBlocks.BROKEN_MACHINERY);
    public static final Item CRYO_POD = block(DeepSpaceBlocks.CRYO_POD);
    public static final Item WEATHERED_PANEL = block(DeepSpaceBlocks.WEATHERED_PANEL);
    public static final Item WEATHERED_FLOOR = block(DeepSpaceBlocks.WEATHERED_FLOOR);
    public static final Item EMBER_ROCK = block(DeepSpaceBlocks.EMBER_ROCK);
    public static final Item NEBULA_GAS_COLLECTOR = block(DeepSpaceBlocks.NEBULA_GAS_COLLECTOR);
    public static final Item HORIZON_ARRAY = block(DeepSpaceBlocks.HORIZON_ARRAY);

    /** Research sample (Derelict Salvage): the survey ship's and the freighter's flight recorders. */
    public static final Item FLIGHT_RECORDER = simple("flight_recorder", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Research sample (Station Archives): Threshold Station's science archive. */
    public static final Item STATION_ARCHIVE = simple("station_archive", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Research sample (Ark Genetics): the seed ark's sealed vault core. */
    public static final Item ARK_SEED_CORE = simple("ark_seed_core", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Compressed nebular gas (Nebula Gas Collector, only in the Ember Nebula); research sample of Nebular Chemistry. */
    public static final Item NEBULAR_GAS = simple("nebular_gas", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));
    /** The Horizon Array's long observation of Erebus; research sample of Singularity Physics. */
    public static final Item SINGULARITY_DATASET = simple("singularity_dataset", new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

    private DeepSpaceItems() {}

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
