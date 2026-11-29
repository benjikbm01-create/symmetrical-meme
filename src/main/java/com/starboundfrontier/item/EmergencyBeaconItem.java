package com.starboundfrontier.item;

import earth.terrarium.adastra.common.planets.AdAstraData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Emergency Recovery Beacon: the last-resort way home when a spacecraft is stranded without fuel.
 * <p>
 * Channelled for five seconds, it calls a recovery capsule that returns <em>the pilot only</em> to their Overworld
 * respawn point. The spacecraft, its cargo and its fuel stay where they are, so the player still has to go back for
 * them, and the pilot arrives exhausted. The world is never soft-locked, but fuel planning still matters.
 */
public class EmergencyBeaconItem extends Item {

    public static final int CHANNEL_TICKS = 100;
    public static final int EXHAUSTION_TICKS = 20 * 120;

    public EmergencyBeaconItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isPassenger()) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("message.starbound_frontier.beacon.dismount").withStyle(ChatFormatting.RED), true);
            return InteractionResultHolder.fail(stack);
        }
        if (!AdAstraData.isPlanet(level.dimension()) || level.dimension() == Level.OVERWORLD) {
            if (!level.isClientSide()) player.displayClientMessage(Component.translatable("message.starbound_frontier.beacon.no_need").withStyle(ChatFormatting.YELLOW), true);
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1, 1.4f);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel)) return stack;
        ServerLevel home = player.server.getLevel(player.getRespawnDimension());
        if (home == null || home.dimension() != Level.OVERWORLD) home = player.server.overworld();
        BlockPos target = player.getRespawnPosition() != null && player.getRespawnDimension() == Level.OVERWORLD
            ? player.getRespawnPosition() : home.getSharedSpawnPos();
        Vec3 pos = Vec3.atBottomCenterOf(target).add(0, 1, 0);
        player.changeDimension(new DimensionTransition(home, pos, Vec3.ZERO, player.getYRot(), player.getXRot(), DimensionTransition.DO_NOTHING));
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, EXHAUSTION_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, EXHAUSTION_TICKS, 1));
        player.addEffect(new MobEffectInstance(MobEffects.HUNGER, EXHAUSTION_TICKS / 2, 1));
        player.getFoodData().setFoodLevel(Math.min(player.getFoodData().getFoodLevel(), 6));
        player.displayClientMessage(Component.translatable("message.starbound_frontier.beacon.rescued").withStyle(ChatFormatting.GOLD), false);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return CHANNEL_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starbound_frontier.emergency_beacon.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.starbound_frontier.emergency_beacon.2").withStyle(ChatFormatting.RED));
    }
}
