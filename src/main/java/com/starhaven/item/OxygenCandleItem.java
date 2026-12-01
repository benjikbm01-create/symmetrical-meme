package com.starhaven.item;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Oxygen Candle: an emergency chemical oxygen generator (a chlorate core burned in a small canister, as on real
 * spacecraft). Right-click while wearing the spacesuit to release 90 O₂ into the suit and tanks. One use; it is a
 * last resort made from materials, not free air — a fully charged suit wastes the rest.
 */
public class OxygenCandleItem extends Item {

    public OxygenCandleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        if (!Oxygen.wearsFullSuit(sp)) {
            sp.displayClientMessage(Component.translatable("message.starhaven.candle_need_suit").withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }
        if (Oxygen.room(sp) <= 0) {
            sp.displayClientMessage(Component.translatable("message.starhaven.candle_full").withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }
        int got = Oxygen.fill(sp, StarhavenConfig.CANDLE.get());
        if (!sp.getAbilities().instabuild) stack.shrink(1);
        ModSounds.play(level, sp.blockPosition(), ModSounds.OXYGEN_REFILL, 0.8f, 0.7f);
        sp.displayClientMessage(Component.translatable("message.starhaven.candle_used", got, Oxygen.time(Oxygen.total(sp))).withStyle(ChatFormatting.GREEN), true);
        sp.getCooldowns().addCooldown(this, 40);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen_candle", StarhavenConfig.CANDLE.get()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen_candle.use").withStyle(ChatFormatting.GRAY));
    }
}
