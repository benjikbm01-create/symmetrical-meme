package com.starhaven.ancient;

import com.starhaven.Starhaven;
import com.starhaven.ancient.item.RelicItems;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7E items: the ancient building set's block items, the ruins' materials (alloy scrap and the ingot refined from
 * it, power cells), and the guardians' unique rewards ({@link RelicItems}: what they are is in the spoiler file only).
 */
public final class AncientItems {

    static final List<Item> TAB = new ArrayList<>();

    public static final Item ANCIENT_STONE = block(AncientBlocks.ANCIENT_STONE);
    public static final Item ANCIENT_BRICKS = block(AncientBlocks.ANCIENT_BRICKS);
    public static final Item CRACKED_ANCIENT_BRICKS = block(AncientBlocks.CRACKED_ANCIENT_BRICKS);
    public static final Item ANCIENT_TILES = block(AncientBlocks.ANCIENT_TILES);
    public static final Item ANCIENT_GLYPH_STONE = block(AncientBlocks.ANCIENT_GLYPH_STONE);
    public static final Item ANCIENT_PILLAR = block(AncientBlocks.ANCIENT_PILLAR);
    public static final Item ANCIENT_BRICK_STAIRS = block(AncientBlocks.ANCIENT_BRICK_STAIRS);
    public static final Item ANCIENT_BRICK_SLAB = block(AncientBlocks.ANCIENT_BRICK_SLAB);
    public static final Item ANCIENT_BRICK_WALL = block(AncientBlocks.ANCIENT_BRICK_WALL);
    public static final Item ANCIENT_STONE_STAIRS = block(AncientBlocks.ANCIENT_STONE_STAIRS);
    public static final Item ANCIENT_STONE_SLAB = block(AncientBlocks.ANCIENT_STONE_SLAB);
    public static final Item ANCIENT_ALLOY_BLOCK = block(AncientBlocks.ANCIENT_ALLOY_BLOCK);
    public static final Item ANCIENT_ALLOY_GRATE = block(AncientBlocks.ANCIENT_ALLOY_GRATE);
    public static final Item ANCIENT_LAMP = block(AncientBlocks.ANCIENT_LAMP);
    public static final Item ANCIENT_CONDUIT = block(AncientBlocks.ANCIENT_CONDUIT);
    public static final Item ANCIENT_MARKER = block(AncientBlocks.ANCIENT_MARKER);
    public static final Item ANCIENT_COFFER = block(AncientBlocks.ANCIENT_COFFER);

    /** Corroded alloy salvaged from the ruins and their sentinels. */
    public static final Item ANCIENT_ALLOY_SCRAP = simple("ancient_alloy_scrap", new Item.Properties());
    /** Refined from scrap and titanium: what the guardians' rewards are mended with; alloy cladding. */
    public static final Item ANCIENT_ALLOY_INGOT = simple("ancient_alloy_ingot", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Still holds a charge after all this time: wakes a dead socket, lights lamps and conduits. */
    public static final Item ANCIENT_POWER_CELL = simple("ancient_power_cell", new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON));

    // the guardians' unique rewards (vanilla conventions: enchantable, repairable with ancient alloy, no special slots)
    public static final Item ENGINE_HAMMER = reg("engine_hammer", new RelicItems.EngineHammer(new Item.Properties()
        .rarity(Rarity.EPIC).fireResistant().attributes(RelicItems.EngineHammer.attributes())));
    public static final Item HOLLOWMAW_CARAPACE = reg("hollowmaw_carapace", new RelicItems.Carapace(new Item.Properties()
        .rarity(Rarity.EPIC).fireResistant().durability(ArmorItem.Type.CHESTPLATE.getDurability(40))));
    public static final Item GYRE_BOW = reg("gyre_bow", new RelicItems.GyreBow(new Item.Properties()
        .rarity(Rarity.EPIC).fireResistant().durability(900)));

    private AncientItems() {}

    static void init() {}

    private static Item simple(String name, Item.Properties p) {
        return reg(name, new HintItem(name, p));
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return reg(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item reg(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }
}
