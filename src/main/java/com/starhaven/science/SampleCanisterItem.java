package com.starhaven.science;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.world.Planets;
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

/** Sample Canister: right-click outdoors on Mars to collect an Atmospheric Sample for the Research Station. */
public class SampleCanisterItem extends Item {

    public SampleCanisterItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        boolean outside = Planets.isMars(level) && !Planets.isOrbit(level) && Breathing.air(sp) == Breathing.Air.VACUUM;
        if (!outside) {
            sp.displayClientMessage(Component.translatable("message.starhaven.sample_where").withStyle(ChatFormatting.GOLD), true);
            return InteractionResultHolder.fail(stack);
        }
        stack.shrink(1);
        ItemStack sample = new ItemStack(ModItems.ATMOSPHERIC_SAMPLE);
        if (!sp.getInventory().add(sample)) sp.drop(sample, false);
        ModSounds.play(sp.serverLevel(), sp.blockPosition(), ModSounds.SCANNER_COMPLETE, 0.6f, 0.8f);
        sp.displayClientMessage(Component.translatable("message.starhaven.sample_taken").withStyle(ChatFormatting.AQUA), true);
        Hints.show(sp, "research");
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.sample_canister").withStyle(ChatFormatting.GRAY));
    }
}
