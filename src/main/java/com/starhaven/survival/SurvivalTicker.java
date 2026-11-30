package com.starhaven.survival;

import com.starhaven.Starhaven;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Once a second for every player: breathe (consume or refill oxygen), take vacuum damage when out of air, apply the
 * planet's gravity, and send the HUD its environment status. Also welcomes new players with a PDA.
 */
public final class SurvivalTicker {

    public static final ResourceKey<DamageType> VACUUM = ResourceKey.create(Registries.DAMAGE_TYPE, Starhaven.id("vacuum"));
    private static final net.minecraft.resources.ResourceLocation GRAVITY_ID = Starhaven.id("planet_gravity");
    private static final net.minecraft.resources.ResourceLocation FALL_ID = Starhaven.id("planet_fall");

    private SurvivalTicker() {}

    public static void init() {
        ServerTickEvents.END_SERVER_TICK.register(SurvivalTicker::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> welcome(handler.getPlayer()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof LivingEntity living) applyGravity(living);
        });
    }

    private static void welcome(ServerPlayer player) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.welcomed()) return;
        player.setAttached(ModAttachments.PLAYER, data.welcomed(true));
        player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.PDA));
        Hints.show(player, "welcome");
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            applyGravity(player);
            if (player.isSpectator()) continue;
            breathe(player);
        }
    }

    private static void breathe(ServerPlayer player) {
        if (player.getInventory().countItem(net.minecraft.world.item.Items.RAW_IRON) > 0
            || player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT) > 0) Hints.show(player, "first_iron");
        Breathing.Air air = Breathing.air(player);
        boolean creative = player.isCreative();
        boolean suit = Oxygen.wearsFullSuit(player);
        int before = Oxygen.total(player);
        if (air != Breathing.Air.VACUUM) {
            Oxygen.refill(player, Oxygen.REFILL_PER_SECOND);
            if (air == Breathing.Air.HABITAT) Hints.show(player, "habitat_air");
        } else if (!creative) {
            var habitats = com.starhaven.habitat.HabitatManager.get(player.serverLevel());
            var module = habitats.interiorAt(net.minecraft.core.BlockPos.containing(player.getEyePosition()));
            if (module != null) Hints.show(player, "habitat_no_air");
            Hints.show(player, "vacuum");
            if (!suit) {
                hurt(player, 3.0f);
                player.displayClientMessage(Component.translatable("message.starhaven.no_suit").withStyle(ChatFormatting.RED), true);
            } else {
                int missing = Oxygen.consume(player, 20);
                int after = Oxygen.total(player);
                if (missing > 0) {
                    hurt(player, 2.0f);
                    player.displayClientMessage(Component.translatable("message.starhaven.out_of_oxygen").withStyle(ChatFormatting.RED), true);
                } else if (crossed(before, after, 30 * 20) || crossed(before, after, 10 * 20)) {
                    player.displayClientMessage(Component.translatable("message.starhaven.low_oxygen", Oxygen.seconds(after))
                        .withStyle(ChatFormatting.GOLD), true);
                    player.playNotifySound(SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.9f, 0.6f);
                    Hints.show(player, "low_oxygen");
                }
            }
        }
        ModNetwork.sendEnvironment(player, air);
    }

    private static boolean crossed(int before, int after, int threshold) {
        return before > threshold && after <= threshold;
    }

    private static void hurt(ServerPlayer player, float amount) {
        DamageSource source = new DamageSource(player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(VACUUM));
        player.hurt(source, amount);
    }

    /** Moon gravity: lower gravity attribute and softer falls, removed again on Earth. */
    public static void applyGravity(LivingEntity entity) {
        double g = Planets.gravity(entity.level());
        AttributeInstance gravity = entity.getAttribute(Attributes.GRAVITY);
        AttributeInstance fall = entity.getAttribute(Attributes.FALL_DAMAGE_MULTIPLIER);
        if (gravity == null) return;
        if (g >= 0.999) {
            gravity.removeModifier(GRAVITY_ID);
            if (fall != null) fall.removeModifier(FALL_ID);
            return;
        }
        if (!gravity.hasModifier(GRAVITY_ID)) {
            gravity.addTransientModifier(new AttributeModifier(GRAVITY_ID, g - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (fall != null && !fall.hasModifier(FALL_ID)) {
            fall.addTransientModifier(new AttributeModifier(FALL_ID, g - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
