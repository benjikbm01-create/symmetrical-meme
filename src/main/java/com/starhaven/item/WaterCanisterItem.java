package com.starhaven.item;

import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Water Canister: holds 8 units of water from a Water Extractor. Right-click a Hydroponic Tray to water it (crops on a
 * watered tray grow twice as fast for a while); an Atmospheric Processor takes water from it too.
 */
public class WaterCanisterItem extends Item {

    public static final int CAPACITY = 8;

    public WaterCanisterItem(Properties properties) {
        super(properties);
    }

    public static int water(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.WATER, 0);
    }

    public static void setWater(ItemStack stack, int value) {
        stack.set(ModDataComponents.WATER, Mth.clamp(value, 0, CAPACITY));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        BlockState state = context.getLevel().getBlockState(context.getClickedPos());
        if (!(state.getBlock() instanceof HydroponicTrayBlock)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        if (water(stack) <= 0) {
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(
                Component.translatable("message.starhaven.canister_empty").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        if (context.getLevel().isClientSide()) return InteractionResult.SUCCESS;
        if (HydroponicTrayBlock.water(context.getLevel(), context.getClickedPos(), state)) {
            setWater(stack, water(stack) - 1);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * water(stack) / CAPACITY); }
    @Override public int getBarColor(ItemStack stack) { return 0x4FA8E0; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.water", water(stack), CAPACITY).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.water_use").withStyle(ChatFormatting.GRAY));
    }
}
