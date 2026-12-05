package com.starhaven.equipment;

import com.starhaven.Starhaven;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.equipment.FamilyItem.Ability;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.nyx.NyxItems;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Stage 7D: every equipment-family item, its tool tier and armour material, the Suit Seal Kit and the equipment
 * creative tab. Numbers are compared with Netherite in docs/spoilers/STAGE7_SPOILERS.md (equipment section).
 */
public final class EquipmentItems {

    private static final List<Item> TAB = new ArrayList<>();

    // ------------------------------------------------------------------ tiers (uses, speed, damage, harvest, enchant, repair)
    // Netherite for comparison: 2031, 9.0, 4.0, everything, 15.
    public static final EquipmentTier TITANIUM_TIER = new EquipmentTier(780, 7.0f, 2.5f, BlockTags.INCORRECT_FOR_IRON_TOOL, 18,
        () -> ModItems.TITANIUM_INGOT);
    public static final EquipmentTier INFERNITE_TIER = new EquipmentTier(1250, 7.5f, 3.0f, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 9,
        () -> ObsidianItems.INFERNITE_INGOT);
    public static final EquipmentTier FERRITE_TIER = new EquipmentTier(2400, 5.5f, 2.5f, BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 8,
        () -> ObsidianItems.FERRITE_INGOT);
    public static final EquipmentTier ABYSSAL_TIER = new EquipmentTier(1100, 7.0f, 2.0f, BlockTags.INCORRECT_FOR_IRON_TOOL, 16,
        () -> HalcyonItems.ABYSSAL_NODULE);
    public static final EquipmentTier CRYO_TIER = new EquipmentTier(900, 6.0f, 3.0f, BlockTags.INCORRECT_FOR_IRON_TOOL, 14,
        () -> NyxItems.CRYO_CRYSTAL);
    public static final EquipmentTier VERDANT_TIER = new EquipmentTier(640, 6.0f, 1.0f, BlockTags.INCORRECT_FOR_IRON_TOOL, 16,
        () -> ElysianItems.VITALIS_ROOT);

    // ------------------------------------------------------------------ armour materials
    // Netherite for comparison: 3/8/6/3 (20), toughness 3, knockback resistance 0.1 a piece, durability ×37, enchant 15.
    public static final Holder<ArmorMaterial> TITANIUM_ARMOR = material("titanium", 2, 6, 5, 2, 18, SoundEvents.ARMOR_EQUIP_IRON,
        () -> ModItems.TITANIUM_INGOT, 1.0f, 0f);
    public static final Holder<ArmorMaterial> INFERNITE_ARMOR = material("infernite", 3, 7, 6, 3, 9, SoundEvents.ARMOR_EQUIP_NETHERITE,
        () -> ObsidianItems.INFERNITE_INGOT, 2.0f, 0f);
    public static final Holder<ArmorMaterial> FERRITE_ARMOR = material("ferrite", 3, 7, 5, 3, 8, SoundEvents.ARMOR_EQUIP_IRON,
        () -> ObsidianItems.FERRITE_INGOT, 2.5f, 0.05f);
    public static final Holder<ArmorMaterial> ABYSSAL_ARMOR = material("abyssal", 2, 5, 4, 2, 16, SoundEvents.ARMOR_EQUIP_TURTLE,
        () -> HalcyonItems.ABYSSAL_NODULE, 1.0f, 0f);
    public static final Holder<ArmorMaterial> CRYO_ARMOR = material("cryo", 2, 6, 5, 2, 14, SoundEvents.ARMOR_EQUIP_DIAMOND,
        () -> NyxItems.CRYO_CRYSTAL, 1.5f, 0f);
    public static final Holder<ArmorMaterial> VERDANT_ARMOR = material("verdant", 1, 3, 2, 1, 16, SoundEvents.ARMOR_EQUIP_LEATHER,
        () -> ElysianItems.VITALIS_ROOT, 0f, 0f);

    /** Durability multipliers (vanilla: iron 15, diamond 33, netherite 37). */
    private static final int TITANIUM_DUR = 22, INFERNITE_DUR = 30, FERRITE_DUR = 36, ABYSSAL_DUR = 24, CRYO_DUR = 18, VERDANT_DUR = 12;

    // ------------------------------------------------------------------ items
    public static final Item TITANIUM_SWORD = register("titanium_sword", new FamilyTools.Sword(Family.TITANIUM, Set.of(), TITANIUM_TIER,
        new Item.Properties().attributes(SwordItem.createAttributes(TITANIUM_TIER, 3, -2.3f))));
    public static final Item TITANIUM_PICKAXE = register("titanium_pickaxe", new FamilyTools.Pickaxe(Family.TITANIUM, Set.of(), TITANIUM_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(TITANIUM_TIER, 1.0f, -2.8f))));
    public static final Item TITANIUM_AXE = register("titanium_axe", new FamilyTools.Axe(Family.TITANIUM, Set.of(), TITANIUM_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(TITANIUM_TIER, 5.5f, -3.0f))));
    public static final Item TITANIUM_SHOVEL = register("titanium_shovel", new FamilyTools.Shovel(Family.TITANIUM, Set.of(), TITANIUM_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(TITANIUM_TIER, 1.5f, -3.0f))));
    public static final Item TITANIUM_HOE = register("titanium_hoe", new FamilyTools.Hoe(Family.TITANIUM, Set.of(), TITANIUM_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(TITANIUM_TIER, -2.5f, -0.5f))));
    public static final Item TITANIUM_HELMET = armor("titanium_helmet", Family.TITANIUM, TITANIUM_ARMOR, ArmorItem.Type.HELMET, TITANIUM_DUR);
    public static final Item TITANIUM_CHESTPLATE = armor("titanium_chestplate", Family.TITANIUM, TITANIUM_ARMOR, ArmorItem.Type.CHESTPLATE, TITANIUM_DUR);
    public static final Item TITANIUM_LEGGINGS = armor("titanium_leggings", Family.TITANIUM, TITANIUM_ARMOR, ArmorItem.Type.LEGGINGS, TITANIUM_DUR);
    public static final Item TITANIUM_BOOTS = armor("titanium_boots", Family.TITANIUM, TITANIUM_ARMOR, ArmorItem.Type.BOOTS, TITANIUM_DUR);

    private static final Set<Ability> SMELT = Set.of(Ability.AUTO_SMELT);
    public static final Item INFERNITE_PICKAXE = register("infernite_pickaxe", new FamilyTools.Pickaxe(Family.INFERNITE, SMELT, INFERNITE_TIER,
        new Item.Properties().fireResistant().attributes(DiggerItem.createAttributes(INFERNITE_TIER, 1.0f, -2.8f))));
    public static final Item INFERNITE_AXE = register("infernite_axe", new FamilyTools.Axe(Family.INFERNITE, SMELT, INFERNITE_TIER,
        new Item.Properties().fireResistant().attributes(DiggerItem.createAttributes(INFERNITE_TIER, 5.0f, -3.0f))));
    public static final Item INFERNITE_SHOVEL = register("infernite_shovel", new FamilyTools.Shovel(Family.INFERNITE, SMELT, INFERNITE_TIER,
        new Item.Properties().fireResistant().attributes(DiggerItem.createAttributes(INFERNITE_TIER, 1.5f, -3.0f))));
    public static final Item INFERNITE_HELMET = armor("infernite_helmet", Family.INFERNITE, INFERNITE_ARMOR, ArmorItem.Type.HELMET, INFERNITE_DUR);
    public static final Item INFERNITE_CHESTPLATE = armor("infernite_chestplate", Family.INFERNITE, INFERNITE_ARMOR, ArmorItem.Type.CHESTPLATE, INFERNITE_DUR);
    public static final Item INFERNITE_LEGGINGS = armor("infernite_leggings", Family.INFERNITE, INFERNITE_ARMOR, ArmorItem.Type.LEGGINGS, INFERNITE_DUR);
    public static final Item INFERNITE_BOOTS = armor("infernite_boots", Family.INFERNITE, INFERNITE_ARMOR, ArmorItem.Type.BOOTS, INFERNITE_DUR);

    private static final Set<Ability> DIG = Set.of(Ability.EXCAVATE);
    public static final Item FERRITE_PICKAXE = register("ferrite_pickaxe", new FamilyTools.Pickaxe(Family.FERRITE, DIG, FERRITE_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(FERRITE_TIER, 1.5f, -3.0f))));
    public static final Item FERRITE_SHOVEL = register("ferrite_shovel", new FamilyTools.Shovel(Family.FERRITE, DIG, FERRITE_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(FERRITE_TIER, 2.0f, -3.2f))));
    public static final Item FERRITE_HELMET = armor("ferrite_helmet", Family.FERRITE, FERRITE_ARMOR, ArmorItem.Type.HELMET, FERRITE_DUR);
    public static final Item FERRITE_CHESTPLATE = armor("ferrite_chestplate", Family.FERRITE, FERRITE_ARMOR, ArmorItem.Type.CHESTPLATE, FERRITE_DUR);
    public static final Item FERRITE_LEGGINGS = armor("ferrite_leggings", Family.FERRITE, FERRITE_ARMOR, ArmorItem.Type.LEGGINGS, FERRITE_DUR);
    public static final Item FERRITE_BOOTS = armor("ferrite_boots", Family.FERRITE, FERRITE_ARMOR, ArmorItem.Type.BOOTS, FERRITE_DUR);

    private static final Set<Ability> WET = Set.of(Ability.WATER_MINING);
    public static final Item ABYSSAL_PICKAXE = register("abyssal_pickaxe", new FamilyTools.Pickaxe(Family.ABYSSAL, WET, ABYSSAL_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(ABYSSAL_TIER, 1.0f, -2.8f))));
    public static final Item ABYSSAL_SHOVEL = register("abyssal_shovel", new FamilyTools.Shovel(Family.ABYSSAL, WET, ABYSSAL_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(ABYSSAL_TIER, 1.5f, -3.0f))));
    public static final Item ABYSSAL_HELMET = armor("abyssal_helmet", Family.ABYSSAL, ABYSSAL_ARMOR, ArmorItem.Type.HELMET, ABYSSAL_DUR);
    public static final Item ABYSSAL_CHESTPLATE = armor("abyssal_chestplate", Family.ABYSSAL, ABYSSAL_ARMOR, ArmorItem.Type.CHESTPLATE, ABYSSAL_DUR);
    public static final Item ABYSSAL_LEGGINGS = armor("abyssal_leggings", Family.ABYSSAL, ABYSSAL_ARMOR, ArmorItem.Type.LEGGINGS, ABYSSAL_DUR);
    public static final Item ABYSSAL_BOOTS = armor("abyssal_boots", Family.ABYSSAL, ABYSSAL_ARMOR, ArmorItem.Type.BOOTS, ABYSSAL_DUR);

    public static final Item CRYO_SWORD = register("cryo_sword", new FamilyTools.Sword(Family.CRYO, Set.of(Ability.FROSTBITE), CRYO_TIER,
        new Item.Properties().attributes(SwordItem.createAttributes(CRYO_TIER, 3, -2.2f))));
    public static final Item CRYO_HELMET = armor("cryo_helmet", Family.CRYO, CRYO_ARMOR, ArmorItem.Type.HELMET, CRYO_DUR);
    public static final Item CRYO_CHESTPLATE = armor("cryo_chestplate", Family.CRYO, CRYO_ARMOR, ArmorItem.Type.CHESTPLATE, CRYO_DUR);
    public static final Item CRYO_LEGGINGS = armor("cryo_leggings", Family.CRYO, CRYO_ARMOR, ArmorItem.Type.LEGGINGS, CRYO_DUR);
    public static final Item CRYO_BOOTS = armor("cryo_boots", Family.CRYO, CRYO_ARMOR, ArmorItem.Type.BOOTS, CRYO_DUR);

    public static final Item VERDANT_HOE = register("verdant_hoe", new FamilyTools.Hoe(Family.VERDANT, Set.of(Ability.HARVEST), VERDANT_TIER,
        new Item.Properties().attributes(DiggerItem.createAttributes(VERDANT_TIER, -1.0f, -1.0f))));
    public static final Item VERDANT_BOOTS = register("verdant_boots", new FamilyArmorItem(Family.VERDANT, Set.of(Ability.GARDEN_STEP),
        VERDANT_ARMOR, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(VERDANT_DUR))));

    /** Template for sealing family armour with a spacesuit piece at a Smithing Table (made in the Fabricator). */
    public static final Item SUIT_SEAL_KIT = register("suit_seal_kit", new SmithingTemplateItem(
        Component.translatable("item.starhaven.suit_seal_kit.applies_to").withStyle(net.minecraft.ChatFormatting.BLUE),
        Component.translatable("item.starhaven.suit_seal_kit.ingredients").withStyle(net.minecraft.ChatFormatting.BLUE),
        Component.translatable("item.starhaven.suit_seal_kit.title").withStyle(net.minecraft.ChatFormatting.GRAY),
        Component.translatable("item.starhaven.suit_seal_kit.base_slot"),
        Component.translatable("item.starhaven.suit_seal_kit.additions_slot"),
        armorIcons(), armorIcons()));

    /** Every family item in tab order (the kit last). */
    public static List<Item> all() {
        return List.copyOf(TAB);
    }

    public static CreativeModeTab TAB_GROUP;

    private EquipmentItems() {}

    private static List<ResourceLocation> armorIcons() {
        return List.of(ResourceLocation.withDefaultNamespace("item/empty_armor_slot_helmet"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_chestplate"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_leggings"),
            ResourceLocation.withDefaultNamespace("item/empty_armor_slot_boots"));
    }

    private static Holder<ArmorMaterial> material(String name, int helmet, int chest, int legs, int boots, int enchant,
                                                 Holder<SoundEvent> sound, Supplier<Item> repair, float toughness, float knockback) {
        EnumMap<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, helmet);
        defense.put(ArmorItem.Type.CHESTPLATE, chest);
        defense.put(ArmorItem.Type.LEGGINGS, legs);
        defense.put(ArmorItem.Type.BOOTS, boots);
        defense.put(ArmorItem.Type.BODY, chest);
        return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, Starhaven.id(name), new ArmorMaterial(defense, enchant, sound,
            () -> Ingredient.of(repair.get()), List.of(new ArmorMaterial.Layer(Starhaven.id(name))), toughness, knockback));
    }

    private static Item armor(String name, Family family, Holder<ArmorMaterial> material, ArmorItem.Type type, int durability) {
        Item.Properties props = new Item.Properties().durability(type.getDurability(durability));
        if (family == Family.INFERNITE) props.fireResistant();
        return register(name, new FamilyArmorItem(family, EnumSet.noneOf(Ability.class), material, type, props));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }

    public static void init() {
        SuitSeal.init();
        TAB_GROUP = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Starhaven.id("equipment"), FabricItemGroup.builder()
            .title(Component.translatable("itemGroup.starhaven.equipment"))
            .icon(() -> new ItemStack(TITANIUM_PICKAXE))
            .displayItems((params, output) -> TAB.forEach(output::accept))
            .build());
        EquipmentAbilities.init();
    }
}
