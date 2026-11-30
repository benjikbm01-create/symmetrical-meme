package com.starhaven.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** A machine whose right-click opens a server-driven panel instead of an inventory menu. */
public class PanelMachineBlock extends MachineBlock {

    private final InteractiveBlocks.Use open;

    public PanelMachineBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory,
                             Supplier<BlockEntityType<?>> type, InteractiveBlocks.Use open) {
        super(properties, factory, type);
        this.open = open;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) open.use(sp, pos, state);
        return InteractionResult.CONSUME;
    }
}
