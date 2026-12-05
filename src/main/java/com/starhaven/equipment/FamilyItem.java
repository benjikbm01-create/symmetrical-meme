package com.starhaven.equipment;

import net.minecraft.world.item.ItemStack;

import java.util.Set;

/**
 * An item of an equipment family. The abilities are looked up through this interface (never by item id), so a later
 * item (Stage 7E's unique rewards) can reuse a family and any combination of abilities.
 */
public interface FamilyItem {

    /** What an item can do beyond its vanilla role. Armour abilities belong to the family (see {@link Family}). */
    enum Ability {
        /** Mined drops come out smelted (not with Silk Touch, not while sneaking). */
        AUTO_SMELT,
        /** Breaks a 3×3 plane of the same kind of block (not while sneaking), at a slower pace. */
        EXCAVATE,
        /** No mining slowdown under water, swimming or floating. */
        WATER_MINING,
        /** Hits slow the target; extra damage to heat-born (fire-immune) creatures. */
        FROSTBITE,
        /** Use on a ripe crop: harvest it and replant from its own seeds; tills 3×3 (not while sneaking). */
        HARVEST,
        /** Boots: no trampling of farmland, berry bushes neither scratch nor slow. */
        GARDEN_STEP
    }

    Family family();

    Set<Ability> abilities();

    static boolean has(ItemStack stack, Ability ability) {
        return stack.getItem() instanceof FamilyItem f && f.abilities().contains(ability);
    }
}
