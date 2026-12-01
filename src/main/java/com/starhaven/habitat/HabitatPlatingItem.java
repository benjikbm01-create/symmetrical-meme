package com.starhaven.habitat;

import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;

/**
 * Habitat Insulation / Radiation Lining / Pressure Plating: right-click any hull block of a habitat module to fit the
 * specialisation to that whole module (one item per module). The habitat's status line and the PDA show what is fitted.
 */
public class HabitatPlatingItem extends Item {

    private final HabitatModule.Plating plating;

    public HabitatPlatingItem(HabitatModule.Plating plating, Properties properties) {
        super(properties);
        this.plating = plating;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || context.getPlayer() == null) return InteractionResult.SUCCESS;
        HabitatManager habitats = HabitatManager.get(level);
        HabitatModule m = habitats.moduleAt(context.getClickedPos());
        var player = context.getPlayer();
        if (m == null) {
            player.displayClientMessage(Component.translatable("message.starhaven.plating_no_module").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        if (!habitats.fit(m, plating)) {
            player.displayClientMessage(Component.translatable("message.starhaven.plating_already",
                Component.translatable("module.starhaven." + m.type.id())).withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        ModSounds.play(level, context.getClickedPos(), ModSounds.BUILD_MODULE, 0.8f, 1.2f);
        player.displayClientMessage(Component.translatable("message.starhaven.plating_fitted", getDescription(),
            Component.translatable("module.starhaven." + m.type.id())).withStyle(ChatFormatting.GREEN), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.plating." + plating.name().toLowerCase()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.plating.use").withStyle(ChatFormatting.GRAY));
    }
}
