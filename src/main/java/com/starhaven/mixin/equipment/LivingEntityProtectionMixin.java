package com.starhaven.mixin.equipment;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.starhaven.equipment.EquipmentAbilities;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Stage 7D armour protection: family armour adds protection points against its damage kind to the enchantments'
 * points, before the vanilla cap ({@code CombatRules.getDamageAfterMagicAbsorb}: at most 20 points, 80 %).
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityProtectionMixin {

    @ModifyExpressionValue(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F"))
    private float starhaven$familyProtection(float enchanted, DamageSource source) {
        return enchanted + EquipmentAbilities.protection((LivingEntity) (Object) this, source);
    }
}
