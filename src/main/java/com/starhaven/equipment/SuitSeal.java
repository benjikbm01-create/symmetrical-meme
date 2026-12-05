package com.starhaven.equipment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.starhaven.Starhaven;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Stage 7D spacesuit integration. Family armour is ordinary armour: it does not seal against vacuum and never supplies
 * oxygen. At a Smithing Table a <b>Suit Seal Kit</b> fuses one family piece with the matching spacesuit piece (which is
 * used up): the result keeps the family piece's stats, enchantments, damage and abilities and is from then on also that
 * spacesuit piece for every suit rule ({@link com.starhaven.survival.Suits#isSuitPiece}). A sealed chestplate takes over
 * the spacesuit chestplate's modules and jetpack propellant, and carries modules like it. The suit's oxygen supply,
 * tanks, refills and every module requirement stay exactly as they were — sealing adds no oxygen and no capacity.
 */
public final class SuitSeal {

    /** Marks a family armour piece sealed for vacuum (a spacesuit piece in all suit rules). */
    public static final DataComponentType<Boolean> SEALED = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
        Starhaven.id("suit_sealed"), DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());

    /** Armour a Suit Seal Kit accepts (every family armour piece; generated tag). */
    public static final TagKey<Item> SEALABLE = TagKey.create(Registries.ITEM, Starhaven.id("sealable_armor"));

    private SuitSeal() {}

    public static boolean sealed(ItemStack stack) {
        return Boolean.TRUE.equals(stack.get(SEALED));
    }

    /** The spacesuit piece for an armour slot (null for other slots). */
    public static Item spacesuitFor(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ModItems.SPACESUIT_HELMET;
            case CHEST -> ModItems.SPACESUIT_CHESTPLATE;
            case LEGS -> ModItems.SPACESUIT_LEGGINGS;
            case FEET -> ModItems.SPACESUIT_BOOTS;
            default -> null;
        };
    }

    /** Whether this stack seals the given slot: the spacesuit piece itself, or a sealed armour piece for that slot. */
    public static boolean sealsSlot(ItemStack stack, EquipmentSlot slot) {
        Item suit = spacesuitFor(slot);
        if (suit == null) return false;
        if (stack.is(suit)) return true;
        return sealed(stack) && stack.getItem() instanceof ArmorItem a && a.getEquipmentSlot() == slot;
    }

    /** The result of sealing {@code base} with {@code suitPiece}, or empty if they do not belong together. */
    public static ItemStack seal(ItemStack base, ItemStack suitPiece) {
        if (!base.is(SEALABLE) || sealed(base) || !(base.getItem() instanceof ArmorItem armor)) return ItemStack.EMPTY;
        if (!suitPiece.is(spacesuitFor(armor.getEquipmentSlot()))) return ItemStack.EMPTY;
        ItemStack out = base.copyWithCount(1);
        out.set(SEALED, true);
        if (armor.getEquipmentSlot() == EquipmentSlot.CHEST) {
            var modules = suitPiece.get(ModDataComponents.SUIT_MODULES);
            if (modules != null && !modules.isEmpty()) out.set(ModDataComponents.SUIT_MODULES, modules);
            Integer fuel = suitPiece.get(ModDataComponents.JETPACK_FUEL);
            if (fuel != null) out.set(ModDataComponents.JETPACK_FUEL, fuel);
        }
        return out;
    }

    // ------------------------------------------------------------------ the smithing recipe

    /** {@code starhaven:suit_seal}: template Suit Seal Kit, base any sealable armour, addition the matching suit piece. */
    public static final class Recipe implements SmithingRecipe {

        public static final Recipe INSTANCE = new Recipe();

        @Override
        public boolean isTemplateIngredient(ItemStack stack) {
            return stack.is(EquipmentItems.SUIT_SEAL_KIT);
        }

        @Override
        public boolean isBaseIngredient(ItemStack stack) {
            return stack.is(SEALABLE) && !sealed(stack);
        }

        @Override
        public boolean isAdditionIngredient(ItemStack stack) {
            return stack.is(ModItems.SPACESUIT_HELMET) || stack.is(ModItems.SPACESUIT_CHESTPLATE)
                || stack.is(ModItems.SPACESUIT_LEGGINGS) || stack.is(ModItems.SPACESUIT_BOOTS);
        }

        @Override
        public boolean matches(SmithingRecipeInput input, Level level) {
            return isTemplateIngredient(input.template()) && !seal(input.base(), input.addition()).isEmpty();
        }

        @Override
        public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
            return seal(input.base(), input.addition());
        }

        /** No fixed result (it is the base, sealed): recipe books and audits see nothing to craft. */
        @Override
        public ItemStack getResultItem(HolderLookup.Provider registries) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean isIncomplete() {
            return false;
        }

        @Override
        public RecipeSerializer<?> getSerializer() {
            return SERIALIZER;
        }
    }

    public static final RecipeSerializer<Recipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
        Starhaven.id("suit_seal"), new RecipeSerializer<Recipe>() {
            private final MapCodec<Recipe> codec = MapCodec.unit(Recipe.INSTANCE);
            private final StreamCodec<RegistryFriendlyByteBuf, Recipe> stream = StreamCodec.unit(Recipe.INSTANCE);

            @Override
            public MapCodec<Recipe> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, Recipe> streamCodec() {
                return stream;
            }
        });

    static void init() {}
}
