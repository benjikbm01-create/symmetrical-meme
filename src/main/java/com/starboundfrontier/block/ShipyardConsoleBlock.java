package com.starboundfrontier.block;

import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.spacecraft.ShipyardRules;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class ShipyardConsoleBlock extends Block implements EntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private static final VoxelShape DESK = Block.box(1, 0, 1, 15, 8, 15);
    /** Display housing sits at the back; the front (facing side) is the keyboard ledge. */
    private static final VoxelShape NORTH = Shapes.or(DESK, Block.box(1, 8, 7, 15, 16, 15));
    private static final VoxelShape SOUTH = Shapes.or(DESK, Block.box(1, 8, 1, 15, 16, 9));
    private static final VoxelShape EAST = Shapes.or(DESK, Block.box(1, 8, 1, 9, 16, 15));
    private static final VoxelShape WEST = Shapes.or(DESK, Block.box(7, 8, 1, 15, 16, 15));

    public ShipyardConsoleBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SOUTH;
            case EAST -> EAST;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ShipyardConsoleBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ShipyardConsoleBlockEntity console)) return InteractionResult.PASS;
        Rocket rocket = console.findRocket();
        if (rocket == null) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.shipyard.no_rocket")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        if (ShipyardMenu.isBeingServiced(rocket)) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.shipyard.busy")
                .withStyle(ChatFormatting.RED), true);
            return InteractionResult.CONSUME;
        }
        console.prepareOpen(rocket);
        ((ServerPlayer) player).openMenu(console);
        console.prepareOpen(null);
        player.displayClientMessage(Component.translatable(console.inOrbit()
                ? "message.starbound_frontier.shipyard.orbital" : "message.starbound_frontier.shipyard.ground",
            String.format("%,d", console.energy().getStoredAmount()), String.format("%,d", ShipyardRules.CONSOLE_ENERGY_CAPACITY))
            .withStyle(console.inOrbit() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }
}
