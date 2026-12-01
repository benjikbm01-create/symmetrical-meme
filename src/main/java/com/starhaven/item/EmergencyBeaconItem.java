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
 * Retired in Stage 5 (0.5.0): the Emergency Recovery Beacon used to pull a stranded player back to Earth, which removed
 * the consequences of poor expedition planning. The id stays registered so old saves load; an old beacon no longer
 * teleports. Using it salvages it into the parts it was made of (4 iron ingots, 2 redstone, 1 ender pearl), so nobody
 * loses what they paid for it. Recovery now means fuel reserves, spare oxygen, local resources and friends.
 */
public class EmergencyBeaconItem extends Item {

    public EmergencyBeaconItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide()) {
            player.getInventory().placeItemBackInInventory(new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 4));
            player.getInventory().placeItemBackInInventory(new ItemStack(net.minecraft.world.item.Items.REDSTONE, 2));
            player.getInventory().placeItemBackInInventory(new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL, 1));
            level.playSound(null, player.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 0.8f, 1.2f);
            player.displayClientMessage(Component.translatable("message.starhaven.beacon_retired").withStyle(ChatFormatting.YELLOW), false);
            stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.emergency_beacon_retired").withStyle(ChatFormatting.GRAY));
    }
}
