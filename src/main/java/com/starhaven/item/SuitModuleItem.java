package com.starhaven.item;

import com.starhaven.survival.Suits;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A spacesuit module. Wear the spacesuit chestplate and right-click with the module to install it (3 slots). */
public class SuitModuleItem extends Item {

    public SuitModuleItem(Properties properties) {
        super(properties);
    }

    private String id() {
        return BuiltInRegistries.ITEM.getKey(this).getPath();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (com.starhaven.survival.RadiationRetired.retired(this)) {   // radiation removed: salvage, never install
            com.starhaven.survival.RadiationRetired.salvageInHand(player, stack);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        if (level.isClientSide()) return InteractionResultHolder.success(stack);
        String outcome = Suits.install(player, id());
        boolean ok = outcome.equals("message.starhaven.module_installed");
        player.displayClientMessage(Component.translatable(outcome, getDescription()).withStyle(ok ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        if (ok) {
            level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_NETHERITE.value(), SoundSource.PLAYERS, 1, 1.2f);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResultHolder.consume(stack);
        }
        return InteractionResultHolder.fail(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (com.starhaven.survival.RadiationRetired.retired(this)) {
            com.starhaven.survival.RadiationRetired.tooltip(tooltip);
            return;
        }
        tooltip.add(Component.translatable("tooltip.starhaven." + id()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.suit_module_install").withStyle(ChatFormatting.GRAY));
    }
}
