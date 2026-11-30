package com.starhaven.item;

import com.starhaven.discovery.Discoveries;
import com.starhaven.discovery.Discovery;
import com.starhaven.registry.ModAttachments;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Optional;

/**
 * Handheld scanner: hold right-click while aiming at something for 1.5 seconds. New discoveries go into your PDA.
 */
public class ScannerItem extends Item {

    public static final int SCAN_TICKS = 30;
    public static final double RANGE = 6.0;

    public ScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72_000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPYGLASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    /** What the scanner is aimed at (shared by the server logic and the client's progress ring). */
    public static Optional<Discovery> target(Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getViewVector(1).scale(RANGE));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return Optional.empty();
        BlockPos pos = hit.getBlockPos();
        return Discoveries.of(player.level().getBlockState(pos));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (!(entity instanceof ServerPlayer player)) return;
        int used = getUseDuration(stack, entity) - remaining;
        Optional<Discovery> target = target(player);
        if (target.isEmpty()) {
            if (used % 20 == 10) player.displayClientMessage(Component.translatable("message.starhaven.scan_nothing").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (used % 6 == 0) level.playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.25f, 1.2f + used * 0.02f);
        if (used == SCAN_TICKS) {
            Discovery d = target.get();
            if (!Discoveries.discover(player, d)) {
                player.displayClientMessage(Component.translatable("message.starhaven.scan_known", d.title()).withStyle(ChatFormatting.GRAY), true);
            }
            player.stopUsingItem();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.scanner").withStyle(ChatFormatting.GRAY));
    }

    public static boolean known(Player player, Discovery d) {
        return player.getAttachedOrCreate(ModAttachments.PLAYER).hasDiscovered(d.id());
    }
}
