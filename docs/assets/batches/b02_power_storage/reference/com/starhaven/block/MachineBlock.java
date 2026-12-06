package com.starhaven.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.power.PowerGrids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * A facing machine with a block entity that ticks on the server. Right-click opens its screen (if it has one) or prints
 * its status. Conducts power. Drops its inventory when broken.
 */
public class MachineBlock extends BaseEntityBlock {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    private final BiFunction<BlockPos, BlockState, BlockEntity> factory;
    private final Supplier<BlockEntityType<?>> type;

    public MachineBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, Supplier<BlockEntityType<?>> type) {
        super(properties);
        this.factory = factory;
        this.type = type;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Stage 7: machines with a shaped model collide and select as that shape ({@link MachineShapes}); others stay cubes. */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                 net.minecraft.world.phys.shapes.CollisionContext context) {
        if (shapeKey == null) {
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getResourceKey(this);
            if (key.isEmpty()) return net.minecraft.world.phys.shapes.Shapes.block();
            String path = key.get().location().getPath();
            shapeKey = MachineShapes.known(path) ? path : "";
        }
        return shapeKey.isEmpty() ? net.minecraft.world.phys.shapes.Shapes.block() : MachineShapes.get(shapeKey, state.getValue(FACING));
    }

    private volatile String shapeKey;

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return factory.apply(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (level.isClientSide() || blockEntityType != type.get()) return null;
        return (l, p, s, be) -> ((TickingMachine) be).serverTick((ServerLevel) l, p, s);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof MenuProvider provider) {
            player.openMenu(provider);
        } else if (be instanceof TickingMachine machine) {
            player.displayClientMessage(machine.statusLine(), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) PowerGrids.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof net.minecraft.world.Container container) Containers.dropContents(level, pos, container);
            PowerGrids.invalidate(level);
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Server-side behaviour of our machine block entities. */
    public interface TickingMachine {
        void serverTick(ServerLevel level, BlockPos pos, BlockState state);

        net.minecraft.network.chat.Component statusLine();
    }
}
