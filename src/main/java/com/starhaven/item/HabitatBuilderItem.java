package com.starhaven.item;

import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Habitat Builder. Hold it to see a live preview of the selected module. Right-click the ground (or a module's round
 * port) to build it; right-click the air to choose another module; sneak + right-click a module to take it down for a
 * full refund. Right-click a damaged module to repair it.
 */
public class HabitatBuilderItem extends Item {

    /** Set by the client entrypoint: opens the module picker. */
    public static Runnable openPicker = () -> {};

    public HabitatBuilderItem(Properties properties) {
        super(properties);
    }

    /** Rotation choice set with the R key. */
    public static int turn(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.BUILDER_TURN, 0);
    }

    public static ModuleType selected(ItemStack stack) {
        ModuleType t = ModuleType.byId(stack.getOrDefault(ModDataComponents.SELECTED_MODULE, ModuleType.ROOM.id()));
        return t.buildable() ? t : ModuleType.ROOM;   // Stage 7H: a sealed room is hand-built, never placed
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) openPicker.run();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        HabitatManager manager = HabitatManager.get(level);
        HabitatModule hit = manager.moduleAt(context.getClickedPos());
        if (player.isSecondaryUseActive()) {
            if (hit == null) {
                player.displayClientMessage(Component.translatable("builder.starhaven.sneak_hint").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.FAIL;
            }
            Component problem = HabitatBuilder.deconstruct(level, player, hit);
            player.displayClientMessage(problem != null ? problem.copy().withStyle(ChatFormatting.RED)
                : Component.translatable("builder.starhaven.removed", hit.type.displayName()).withStyle(ChatFormatting.YELLOW), true);
            return problem == null ? InteractionResult.CONSUME : InteractionResult.FAIL;
        }
        if (hit != null && hit.breached() && HabitatBuilder.portAt(hit, context.getClickedPos()) < 0) {
            Component problem = HabitatBuilder.repair(level, player, hit);
            player.displayClientMessage(problem != null ? problem.copy().withStyle(ChatFormatting.RED)
                : Component.translatable("builder.starhaven.repaired").withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }
        BlockHitResult blockHit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), context.getClickedPos(), false);
        ModuleType type = selected(context.getItemInHand());
        HabitatBuilder.Plan plan = HabitatBuilder.plan(level, player, blockHit, type, turn(context.getItemInHand()), manager.modules());
        if (!plan.valid()) {
            player.displayClientMessage(plan.problem().copy().withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        HabitatBuilder.build(level, player, plan);
        player.displayClientMessage(Component.translatable("builder.starhaven.built", type.displayName()).withStyle(ChatFormatting.GREEN), true);
        if (type == ModuleType.AIRLOCK) Hints.show(player, "airlock");
        com.starhaven.network.ModNetwork.syncHabitats(player);
        return InteractionResult.CONSUME;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (selected && entity instanceof ServerPlayer player && level.getGameTime() % 40 == 0) {
            Hints.show(player, "builder");
            com.starhaven.network.ModNetwork.syncHabitats(player);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.builder.selected", selected(stack).displayName()).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.builder").withStyle(ChatFormatting.GRAY));
    }
}
