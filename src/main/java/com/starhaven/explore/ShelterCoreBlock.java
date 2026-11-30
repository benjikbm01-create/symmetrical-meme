package com.starhaven.explore;

import com.mojang.serialization.MapCodec;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Shelter core: right-click for the oxygen left, sneak-right-click to pack the shelter up. */
public class ShelterCoreBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);

    public ShelterCoreBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShelterCoreBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof ShelterCoreBlockEntity c) {
            if (player.isSecondaryUseActive()) {
                c.pack((ServerLevel) level, player);
                player.displayClientMessage(Component.translatable("message.starhaven.shelter_packed").withStyle(ChatFormatting.AQUA), true);
            } else {
                player.displayClientMessage(Component.translatable("message.starhaven.shelter_status", Oxygen.seconds(c.oxygen()))
                    .withStyle(c.oxygen() > 1200 ? ChatFormatting.AQUA : ChatFormatting.GOLD), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
