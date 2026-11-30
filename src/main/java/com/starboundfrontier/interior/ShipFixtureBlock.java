package com.starboundfrontier.interior;

import com.starboundfrontier.navigation.NavigationService;
import com.starboundfrontier.network.SBNetwork;
import com.starboundfrontier.ship.ShipMenus;
import com.starboundfrontier.ship.SpacecraftRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Functional fixtures generated inside spacecraft interiors (unbreakable, not craftable). They act on the ship whose
 * plot contains them, so they work while the ship's exterior is unloaded or the ship is in flight.
 */
public class ShipFixtureBlock extends Block {

    public enum Kind { NAVIGATION, TERMINAL, LIFE_SUPPORT, AIRLOCK }

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape CONSOLE = Shapes.or(Block.box(1, 0, 1, 15, 8, 15), Block.box(1, 8, 7, 15, 15, 15));

    private final Kind kind;

    public ShipFixtureBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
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
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return kind == Kind.NAVIGATION ? CONSOLE : Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer sp)) return InteractionResult.SUCCESS;
        SpacecraftRecord record = Interiors.recordAt(server.getServer(), pos);
        if (record == null) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.interior.detached").withStyle(ChatFormatting.GRAY), true);
            return InteractionResult.CONSUME;
        }
        switch (kind) {
            case NAVIGATION -> SBNetwork.sendNavigation(sp, NavigationService.contextFor(record));
            case TERMINAL -> ShipMenus.openHatch(sp, record);
            case AIRLOCK -> Interiors.exit(sp, record);
            case LIFE_SUPPORT -> {
                boolean online = Interiors.lifeSupportOnline(record);
                player.displayClientMessage(Component.translatable(online ? "message.starbound_frontier.ls.status_online" : "message.starbound_frontier.ls.status_offline",
                        String.format("%,d", record.oxygenMb()), String.format("%,d", record.stats().oxygenCapacity()),
                        String.format("%,d", record.energy()))
                    .withStyle(online ? ChatFormatting.GREEN : ChatFormatting.RED), true);
            }
        }
        return InteractionResult.CONSUME;
    }
}
