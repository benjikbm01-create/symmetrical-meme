package com.starhaven.item;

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
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.List;

/**
 * Emergency Recovery Beacon: hold right-click for 5 seconds to be pulled back to your Earth spawn point. You arrive
 * exhausted, and your spacecraft stays where it is. For when you are stranded without fuel.
 */
public class EmergencyBeaconItem extends Item {

    public static final int CHANNEL_TICKS = 100;

    public EmergencyBeaconItem(Properties properties) {
        super(properties);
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
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.dimension() == Level.OVERWORLD) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("message.starhaven.beacon_home").withStyle(ChatFormatting.YELLOW), true);
            }
            return InteractionResultHolder.fail(player.getItemInHand(hand));
        }
        player.startUsingItem(hand);
        if (!level.isClientSide()) {
            level.playSound(null, player.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 1, 1.5f);
            player.displayClientMessage(Component.translatable("message.starhaven.beacon_channel").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel)) return stack;
        ServerLevel home = player.server.overworld();
        BlockPos target = player.getRespawnDimension() == Level.OVERWORLD && player.getRespawnPosition() != null
            ? player.getRespawnPosition() : home.getSharedSpawnPos();
        int y = home.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, target.getX(), target.getZ());
        player.stopRiding();
        player.teleportTo(home, target.getX() + 0.5, Math.max(y, target.getY()), target.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20 * 60, 1));
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20 * 30, 1));
        home.playSound(null, player.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 1, 1);
        player.displayClientMessage(Component.translatable("message.starhaven.beacon_arrived").withStyle(ChatFormatting.YELLOW), false);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.emergency_beacon").withStyle(ChatFormatting.GRAY));
    }
}
