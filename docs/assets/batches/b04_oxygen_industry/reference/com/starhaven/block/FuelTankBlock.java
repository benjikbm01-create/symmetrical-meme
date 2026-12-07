package com.starhaven.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Fuel Storage Tank. Right-click with Fuel Canisters to pour them in; right-click with an empty hand to read the gauge;
 * sneak + empty hand to draw one canister back out. Docking ports nearby refuel spacecraft from it, and a Fuel
 * Refinery touching it fills it directly.
 */
public class FuelTankBlock extends BaseEntityBlock {

    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);

    public FuelTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelTankBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        // Re-apply the stored fuel so the gauge shows it.
        if (level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank && stack.has(ModDataComponents.FUEL)) {
            int f = tank.fuel();
            tank.take(f);
            tank.add(f);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.FUEL_CANISTER)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) return ItemInteractionResult.FAIL;
        int poured = 0;
        while (!stack.isEmpty() && tank.room() >= 100) {
            tank.add(100);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            poured++;
            if (player.getAbilities().instabuild) break;
        }
        if (poured == 0) {
            player.displayClientMessage(Component.translatable("message.starhaven.tank_full").withStyle(ChatFormatting.GOLD), true);
        } else {
            ModSounds.play(level, pos, ModSounds.REFUEL, 0.8f, 1f);
            player.displayClientMessage(Component.translatable("message.starhaven.tank_filled", poured * 100,
                String.format("%,d", tank.fuel()), String.format("%,d", FuelTankBlockEntity.CAPACITY)).withStyle(ChatFormatting.GREEN), true);
        }
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) return InteractionResult.PASS;
        if (player.isSecondaryUseActive()) {
            if (tank.fuel() < 100) {
                player.displayClientMessage(Component.translatable("message.starhaven.tank_too_low").withStyle(ChatFormatting.GOLD), true);
            } else {
                tank.take(100);
                player.getInventory().placeItemBackInInventory(new ItemStack(ModItems.FUEL_CANISTER));
                ModSounds.play(level, pos, ModSounds.REFUEL, 0.6f, 1.3f);
            }
        }
        player.displayClientMessage(Component.translatable("message.starhaven.tank_gauge", String.format("%,d", tank.fuel()),
            String.format("%,d", FuelTankBlockEntity.CAPACITY)).withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }
}
