package com.starhaven.equipment;

import com.google.common.base.Suppliers;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * A piece of family armour. Vanilla armour in every respect (defence, toughness, enchanting, trims, anvil repair), plus
 * the family's per-piece attributes. It never supplies oxygen and is not a spacesuit piece unless sealed
 * ({@link SuitSeal}).
 */
public class FamilyArmorItem extends ArmorItem implements FamilyItem {

    private final Family family;
    private final Set<Ability> abilities;
    private final Supplier<ItemAttributeModifiers> modifiers;

    public FamilyArmorItem(Family family, Set<Ability> abilities, Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
        this.family = family;
        this.abilities = abilities;
        this.modifiers = Suppliers.memoize(() -> withFamily(super.getDefaultAttributeModifiers()));
    }

    private ItemAttributeModifiers withFamily(ItemAttributeModifiers base) {
        EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(getEquipmentSlot());
        String piece = getType().getName();
        ItemAttributeModifiers out = base;
        switch (family) {
            case INFERNITE -> {
                out = add(out, Attributes.MOVEMENT_SPEED, "speed_" + piece, -0.02, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, slot);
                out = add(out, Attributes.BURNING_TIME, "burning_" + piece, -0.1, AttributeModifier.Operation.ADD_MULTIPLIED_BASE, slot);
            }
            case FERRITE -> {
                out = add(out, Attributes.MOVEMENT_SPEED, "speed_" + piece, -0.02, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, slot);
                out = add(out, Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, "blast_" + piece, 0.15, AttributeModifier.Operation.ADD_VALUE, slot);
            }
            case ABYSSAL -> out = add(out, Attributes.WATER_MOVEMENT_EFFICIENCY, "swim_" + piece, 0.15, AttributeModifier.Operation.ADD_VALUE, slot);
            default -> { }
        }
        return out;
    }

    private ItemAttributeModifiers add(ItemAttributeModifiers mods, Holder<Attribute> attribute, String id, double amount,
                                       AttributeModifier.Operation op, EquipmentSlotGroup slot) {
        return mods.withModifierAdded(attribute, new AttributeModifier(family.modifier(id), amount, op), slot);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers() {
        return modifiers.get();
    }

    @Override
    public Family family() {
        return family;
    }

    @Override
    public Set<Ability> abilities() {
        return abilities;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        EquipmentTooltips.armor(this, getType(), stack, tooltip);
    }
}
