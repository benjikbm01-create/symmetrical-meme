package com.starhaven.item;

import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * Oxygen Tank: carry it anywhere in your inventory; your spacesuit breathes from it after its own supply. Tanks are
 * made empty and filled only from real oxygen: a Suit Refill Station, an Oxygen Generator's tank slot, an Oxygen
 * Storage Tank (sneak-right-click), or the reservoir of the ship or vehicle you sit in. Right-click a ship or vehicle
 * with one to pour it into the craft's reservoir.
 */
public class OxygenTankItem extends Item {

    public OxygenTankItem(Properties properties) {
        super(properties);
    }

    /** Converts a tank from before Stage 4 the first time it sits in an inventory on the server. */
    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level, net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
        if (!level.isClientSide()) Oxygen.migrate(stack);
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return true;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13f * Oxygen.stored(stack) / Math.max(1, Oxygen.capacity(stack)));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0x5BC8F5;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen", Oxygen.stored(stack), Oxygen.capacity(stack), Oxygen.time(Oxygen.stored(stack)))
            .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.oxygen_tank.use").withStyle(ChatFormatting.GRAY));
    }
}
