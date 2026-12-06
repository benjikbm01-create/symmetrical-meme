package com.starhaven.wildlife;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7F items (ids are a contract, docs/STAGE7_WILDLIFE_FOOD.md): what wildlife drops (meat, fish, shellfish and a
 * few brewing ingredients), the cooked foods, the Galley's meals and expedition food, the Galley and the saplings.
 * Food values sit beside vanilla's (raw meat 2–3, cooked 5–8, meals 7–10): variety and a few situational benefits, not
 * a replacement for bread, steak or golden carrots.
 */
public final class WildItems {

    static final List<Item> TAB = new ArrayList<>();
    /** Every Stage 7F food, in tab order (the GameTests check each one's values). */
    public static final List<Item> FOODS = new ArrayList<>();

    private static FoodProperties.Builder food(int nutrition, float saturation) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);
    }

    // ---------------------------------------------------------------- the catch (wildlife drops) and its cooked form
    /** Herd grazers (Mossback, Plumehorn, Shimmerhorn, Duskhorn, Rimeback, Ore Grazer). */
    public static final Item RAW_GRAZER_MEAT = food("raw_grazer_meat", food(3, 0.3f), 64);
    public static final Item GRAZER_STEAK = food("grazer_steak", food(8, 0.8f), 64);
    /** Fish (Frostglint, Reefdart, Sunskipper, Ribbonjaw). */
    public static final Item RAW_ALIEN_FILLET = food("raw_alien_fillet", food(2, 0.1f), 64);
    public static final Item SEARED_FILLET = food("seared_fillet", food(5, 0.6f), 64);
    /** Shellfish (Seep Crab, Ventshell, Coil Snail, Pearlback). */
    public static final Item RAW_SHELLMEAT = food("raw_shellmeat", food(2, 0.2f), 64);
    public static final Item STEAMED_SHELLMEAT = food("steamed_shellmeat", food(6, 0.6f), 64);

    // ---------------------------------------------------------------- ingredients (brewing)
    public static final Item BUOYANT_GEL = simple("buoyant_gel");
    public static final Item EMBER_GLAND = simple("ember_gland");
    public static final Item SHIMMER_SCALE = simple("shimmer_scale");
    public static final Item DELVER_CLAW = simple("delver_claw");
    public static final Item PREDATOR_FANG = simple("predator_fang");

    // ---------------------------------------------------------------- Galley meals
    public static final Item GRAZER_STEW = food("grazer_stew", food(10, 0.8f).usingConvertsTo(Items.BOWL), 1);
    public static final Item REEF_CHOWDER = food("reef_chowder", food(9, 0.8f).usingConvertsTo(Items.BOWL), 1);
    /** Hot enough that heat bothers you less for a minute (Fire Resistance 60 s): for a lava world's edge. */
    public static final Item FRONTIER_CHILI = food("frontier_chili", food(8, 0.7f).usingConvertsTo(Items.BOWL)
        .effect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 60 * 20, 0), 1f), 1);
    /** A restorative broth (Regeneration I 10 s). */
    public static final Item VITALIS_BROTH = food("vitalis_broth", food(7, 0.7f).usingConvertsTo(Items.BOWL)
        .effect(new MobEffectInstance(MobEffects.REGENERATION, 10 * 20, 0), 1f), 1);
    /** Night Vision 2 min: for dark worlds and caves. */
    public static final Item SWEETGLOW_TART = food("sweetglow_tart", food(7, 0.6f)
        .effect(new MobEffectInstance(MobEffects.NIGHT_VISION, 120 * 20, 0), 1f), 16);
    public static final Item STUFFED_SUNPOD = food("stuffed_sunpod", food(9, 0.8f), 16);
    // ---------------------------------------------------------------- expedition food
    /** Light, quick to eat, stacks to 64: what goes in a suit pocket. */
    public static final Item TRAIL_RATION = food("trail_ration", food(6, 0.8f).fast(), 64);
    /** Dolphin's Grace 30 s: for a swim to the next reef. */
    public static final Item DIVER_JERKY = food("diver_jerky", food(4, 0.6f).fast()
        .effect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 30 * 20, 0), 1f), 64);

    // ---------------------------------------------------------------- blocks
    public static final Item GALLEY = block(WildBlocks.GALLEY);
    public static final Item PARASOL_SPROUT = block(WildBlocks.PARASOL_SPROUT);
    public static final Item CLOUDWOOD_SAPLING = block(WildBlocks.CLOUDWOOD_SAPLING);
    public static final Item GLOWWOOD_SAPLING = block(WildBlocks.GLOWWOOD_SAPLING);
    public static final Item SPIRALPALM_SPROUT = block(WildBlocks.SPIRALPALM_SPROUT);
    public static final Item GLOOMWOOD_SAPLING = block(WildBlocks.GLOOMWOOD_SAPLING);
    public static final Item LUMICAP_SPORE = block(WildBlocks.LUMICAP_SPORE);

    public static final List<Item> SAPLINGS = List.of(PARASOL_SPROUT, CLOUDWOOD_SAPLING, GLOWWOOD_SAPLING, SPIRALPALM_SPROUT,
        GLOOMWOOD_SAPLING, LUMICAP_SPORE);

    private WildItems() {}

    static void init() {}

    private static Item food(String name, FoodProperties.Builder food, int stack) {
        Item item = register(name, new HintItem(name, new Item.Properties().stacksTo(stack).food(food.build())));
        FOODS.add(item);
        return item;
    }

    private static Item simple(String name) {
        return register(name, new HintItem(name, new Item.Properties()));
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
