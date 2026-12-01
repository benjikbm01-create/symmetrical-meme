package com.starhaven.halcyon;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Items of the Halcyon system: block items, the alien crops' seeds and harvest, the resources and the probe log. */
public final class HalcyonItems {

    /** Creative tab order (the "Starhaven: Halcyon" tab). */
    static final List<Item> TAB = new ArrayList<>();

    // block items (terrain, plants, the machine)
    public static final Item VIRIDIA_SOIL = block(HalcyonBlocks.VIRIDIA_SOIL);
    public static final Item VIRIDIA_LOAM = block(HalcyonBlocks.VIRIDIA_LOAM);
    public static final Item VIRIDIA_STONE = block(HalcyonBlocks.VIRIDIA_STONE);
    public static final Item SPOREWOOD = block(HalcyonBlocks.SPOREWOOD);
    public static final Item HALCYON_PLANKS = block(HalcyonBlocks.HALCYON_PLANKS);
    public static final Item PARASOL_CAP = block(HalcyonBlocks.PARASOL_CAP);
    public static final Item GLOWFROND = block(HalcyonBlocks.GLOWFROND);
    public static final Item SPOREBELL = block(HalcyonBlocks.SPOREBELL);
    public static final Item SPIRECANE = block(HalcyonBlocks.SPIRECANE);
    public static final Item NERIDIA_SAND = block(HalcyonBlocks.NERIDIA_SAND);
    public static final Item NERIDIA_BASALT = block(HalcyonBlocks.NERIDIA_BASALT);
    public static final Item REEFSTONE = block(HalcyonBlocks.REEFSTONE);
    public static final Item ABYSSAL_NODULES = block(HalcyonBlocks.ABYSSAL_NODULES);
    public static final Item GLOWCORAL = block(HalcyonBlocks.GLOWCORAL);
    public static final Item LANTERN_KELP = block(HalcyonBlocks.LANTERN_KELP);
    public static final Item TIDEFAN = block(HalcyonBlocks.TIDEFAN);
    public static final Item BRINEBLOOM = block(HalcyonBlocks.BRINEBLOOM);
    public static final Item SKYSTONE = block(HalcyonBlocks.SKYSTONE);
    public static final Item AETHER_TURF = block(HalcyonBlocks.AETHER_TURF);
    public static final Item AETHER_CRYSTAL_ORE = block(HalcyonBlocks.AETHER_CRYSTAL_ORE);
    public static final Item WINDREED = block(HalcyonBlocks.WINDREED);
    public static final Item SKYBELL = block(HalcyonBlocks.SKYBELL);
    public static final Item DRIFTVINE = block(HalcyonBlocks.DRIFTVINE);
    public static final Item AETHER_MOSS = block(HalcyonBlocks.AETHER_MOSS);
    public static final Item VULKAR_BASALT = block(HalcyonBlocks.VULKAR_BASALT);
    public static final Item VULKAR_ASH = block(HalcyonBlocks.VULKAR_ASH);
    public static final Item RHENIUM_ORE = block(HalcyonBlocks.RHENIUM_ORE);
    public static final Item EMBERBLOOM = block(HalcyonBlocks.EMBERBLOOM);
    public static final Item CINDERBRUSH = block(HalcyonBlocks.CINDERBRUSH);
    public static final Item ASHCAP = block(HalcyonBlocks.ASHCAP);
    public static final Item EMBER_MOSS = block(HalcyonBlocks.EMBER_MOSS);
    public static final Item TIDAL_GENERATOR = block(HalcyonBlocks.TIDAL_GENERATOR);

    // crops: seeds plant the crop; the harvest is food (sunpod) or fibre (threadleaf)
    public static final Item SUNPOD_SEEDS = register("sunpod_seeds", new ItemNameBlockItem(HalcyonBlocks.SUNPOD_CROP, new Item.Properties()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, List<net.minecraft.network.chat.Component> tip,
                                    net.minecraft.world.item.TooltipFlag flag) {
            tip.add(net.minecraft.network.chat.Component.translatable("tooltip.starhaven.sunpod_seeds").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });
    public static final Item SUNPOD = register("sunpod", new HintItem("sunpod", new Item.Properties().food(
        new FoodProperties.Builder().nutrition(6).saturationModifier(0.7f).build())));
    public static final Item THREADLEAF_SEEDS = register("threadleaf_seeds", new ItemNameBlockItem(HalcyonBlocks.THREADLEAF_CROP, new Item.Properties()) {
        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack stack, TooltipContext ctx, List<net.minecraft.network.chat.Component> tip,
                                    net.minecraft.world.item.TooltipFlag flag) {
            tip.add(net.minecraft.network.chat.Component.translatable("tooltip.starhaven.threadleaf_seeds").withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    });
    public static final Item THREADLEAF_FIBRE = simple("threadleaf_fibre", new Item.Properties());

    // resources
    public static final Item ABYSSAL_NODULE = simple("abyssal_nodule", new Item.Properties());
    public static final Item AETHER_CRYSTAL = simple("aether_crystal", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item RAW_RHENIUM = simple("raw_rhenium", new Item.Properties());
    public static final Item RHENIUM_INGOT = simple("rhenium_ingot", new Item.Properties());
    /** Research sample from the survey probes' caches: Halcyon Survey. */
    public static final Item SURVEY_PROBE_LOG = simple("survey_probe_log", new Item.Properties().rarity(Rarity.UNCOMMON));

    private HalcyonItems() {}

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
