package com.starhaven.explore;

import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Suits;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Jetpack suit module: hold jump in the air to fly upwards briefly. Burns propellant stored in the suit (30 s of
 * thrust when full); refuel by sneak-right-clicking with a Fuel Canister (+10 s each). It lifts you, it does not let
 * you fly around freely: thrust only pushes up, and only while the propellant lasts.
 */
public final class Jetpack {

    public static final int CAPACITY = 600;
    public static final int PER_CANISTER = 200;
    public static final String MODULE = "jetpack";

    private Jetpack() {}

    public static boolean worn(Player player) {
        return Suits.has(player, MODULE);
    }

    public static int fuel(Player player) {
        return player.getItemBySlot(EquipmentSlot.CHEST).getOrDefault(ModDataComponents.JETPACK_FUEL, 0);
    }

    private static void setFuel(Player player, int value) {
        player.getItemBySlot(EquipmentSlot.CHEST).set(ModDataComponents.JETPACK_FUEL, Mth.clamp(value, 0, CAPACITY));
    }

    /** Client reports thrust used; the server deducts it (never more than a second's worth per report). */
    public static void burn(ServerPlayer player, int ticks) {
        if (!worn(player)) return;
        setFuel(player, fuel(player) - Mth.clamp(ticks, 0, 20));
        player.fallDistance = 0;
    }

    /** Sneak-right-click with a Fuel Canister while wearing a jetpack. */
    public static InteractionResultHolder<ItemStack> refuel(Player player, ItemStack canister) {
        if (!player.isSecondaryUseActive() || !canister.is(ModItems.FUEL_CANISTER) || !worn(player)) return InteractionResultHolder.pass(canister);
        if (player.level().isClientSide()) return InteractionResultHolder.success(canister);
        if (fuel(player) > CAPACITY - PER_CANISTER) {
            player.displayClientMessage(Component.translatable("message.starhaven.jetpack_full").withStyle(ChatFormatting.AQUA), true);
            return InteractionResultHolder.fail(canister);
        }
        setFuel(player, fuel(player) + PER_CANISTER);
        if (!player.getAbilities().instabuild) canister.shrink(1);
        player.displayClientMessage(Component.translatable("message.starhaven.jetpack_refuelled", fuel(player) / 20).withStyle(ChatFormatting.GREEN), true);
        return InteractionResultHolder.consume(canister);
    }
}
