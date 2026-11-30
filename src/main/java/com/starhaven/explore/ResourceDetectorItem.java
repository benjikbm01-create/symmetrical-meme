package com.starhaven.explore;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Resource Detector: right-click to send a pulse — the nearest deposit of the tuned resource within range (24 blocks,
 * 48 for the advanced model) shows on the HUD with direction and distance, and the ping rises in pitch the closer it
 * is. Sneak + right-click to tune it to the next resource found where you are.
 */
public class ResourceDetectorItem extends Item {

    private final int range;

    public ResourceDetectorItem(int range, Properties properties) {
        super(properties);
        this.range = range;
    }

    public int range() {
        return range;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel sl) || !(player instanceof ServerPlayer sp)) return InteractionResultHolder.success(stack);
        List<Block> targets = Detector.targets(sl);
        Block current = target(stack, targets);
        if (player.isSecondaryUseActive()) {
            Block next = targets.get((targets.indexOf(current) + 1) % targets.size());
            stack.set(ModDataComponents.DETECTOR_TARGET, BuiltInRegistries.BLOCK.getKey(next).toString());
            sp.displayClientMessage(Component.translatable("message.starhaven.detector_tuned", next.getName()).withStyle(ChatFormatting.AQUA), true);
        } else {
            Detector.pulse(sp, current, range);
            player.getCooldowns().addCooldown(this, 20);
            Hints.show(sp, "detector");
        }
        return InteractionResultHolder.consume(stack);
    }

    private static Block target(ItemStack stack, List<Block> targets) {
        String id = stack.get(ModDataComponents.DETECTOR_TARGET);
        if (id != null) {
            Block b = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id));
            if (targets.contains(b)) return b;
        }
        return targets.get(0);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String id = stack.get(ModDataComponents.DETECTOR_TARGET);
        if (id != null) tooltip.add(Component.translatable("tooltip.starhaven.detector_target",
            BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)).getName()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.detector", range).withStyle(ChatFormatting.GRAY));
    }
}
