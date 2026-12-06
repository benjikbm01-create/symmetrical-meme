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
        if (FIRING.containsKey(player.getUUID())) {
            if (fuel(player) <= 0) setFiring(player, false);
            else FIRING.put(player.getUUID(), player.serverLevel().getGameTime() + FLAMES_TIMEOUT);
        }
    }

    // ------------------------------------------------------------------ Stage 7J: flames other players see

    /** Ticks the flames stay on without a thrust report (the client reports at least every 10 ticks of thrust). */
    static final int FLAMES_TIMEOUT = 30;
    /** Players whose jetpack is firing (server), with the game time the flames go out unless thrust is reported again. */
    private static final java.util.Map<java.util.UUID, Long> FIRING = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The player's client says thrust started or stopped. The server checks it could (jetpack worn, fuel left, not
     * riding) and tells the players who can see them, only when the state changes: one small packet per burst.
     */
    public static void setFiring(ServerPlayer player, boolean on) {
        if (on && (!worn(player) || fuel(player) <= 0 || player.isPassenger())) on = false;
        boolean was = FIRING.containsKey(player.getUUID());
        if (on) FIRING.put(player.getUUID(), player.serverLevel().getGameTime() + FLAMES_TIMEOUT);
        else FIRING.remove(player.getUUID());
        if (was != on) {
            var packet = new com.starhaven.network.ModNetwork.JetpackFlames(player.getId(), on);
            for (ServerPlayer other : net.fabricmc.fabric.api.networking.v1.PlayerLookup.tracking(player)) {
                if (other != player) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(other, packet);
            }
        }
    }

    /** Whether the player's jetpack is firing (server). */
    public static boolean firing(Player player) {
        return FIRING.containsKey(player.getUUID());
    }

    /** Flames go out after the timeout or when the player leaves; a player who comes into view of a firing one is told. */
    public static void registerFlames() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (FIRING.isEmpty() || server.getTickCount() % 5 != 0) return;
            for (var e : FIRING.entrySet()) {
                ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
                if (p == null) FIRING.remove(e.getKey());
                else if (p.serverLevel().getGameTime() > e.getValue() || p.onGround() || !worn(p)) setFiring(p, false);
            }
        });
        net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents.START_TRACKING.register((entity, watcher) -> {
            if (entity instanceof ServerPlayer p && FIRING.containsKey(p.getUUID())) {
                net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(watcher, new com.starhaven.network.ModNetwork.JetpackFlames(p.getId(), true));
            }
        });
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
