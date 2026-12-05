package com.starhaven.equipment;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

/**
 * Stage 7D: the craftable equipment families. Each is made from one planetary material and is a specialised
 * alternative to Netherite, never a straight upgrade (docs/spoilers/STAGE7_SPOILERS.md has the balance table).
 *
 * <p>A family carries the per-piece protection of its armour against one kind of damage, counted in the same
 * "protection points" as the vanilla Protection enchantments and therefore under the same vanilla cap (20 points, 80 %):
 * armour never stacks beyond what enchanting already allows. Stage 7E (unique rewards) can reuse a family's tier, armour
 * material and abilities by implementing {@link FamilyItem}.
 */
public enum Family {
    TITANIUM("titanium", "fall", 2),
    INFERNITE("infernite", "heat", 3),
    FERRITE("ferrite", "mining", 3),
    ABYSSAL("abyssal", null, 0),
    CRYO("cryo", "cold", 3),
    VERDANT("verdant", null, 0);

    private final String id;
    /** Damage-type tag {@code starhaven:equipment_<kind>} this family's armour protects against, or null. */
    private final TagKey<DamageType> protects;
    /** Protection points per worn piece against {@link #protects} (vanilla Fire Protection gives 2 per level). */
    private final int pointsPerPiece;

    Family(String id, String protects, int pointsPerPiece) {
        this.id = id;
        this.protects = protects == null ? null : TagKey.create(Registries.DAMAGE_TYPE, Starhaven.id("equipment_" + protects));
        this.pointsPerPiece = pointsPerPiece;
    }

    public String id() {
        return id;
    }

    public TagKey<DamageType> protects() {
        return protects;
    }

    public int pointsPerPiece() {
        return pointsPerPiece;
    }

    /** Families with a four-piece armour set (and so a full-set bonus). */
    public boolean hasFullSet() {
        return this != VERDANT;
    }

    /** Id of an attribute modifier this family adds (per piece or for the set). */
    public ResourceLocation modifier(String what) {
        return Starhaven.id("equipment/" + id + "/" + what);
    }
}
