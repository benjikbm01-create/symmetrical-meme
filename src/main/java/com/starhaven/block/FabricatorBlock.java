package com.starhaven.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * The Fabricator: right-click to browse every technology and craft it straight from your inventory. Stage 7: a
 * workbench with a print bed and a gantry; after each craft it {@link #WORKING works} for a few seconds (the gantry
 * runs over the bed, the head lights up — drawn by the client's renderer from this state only).
 */
public class FabricatorBlock extends HorizontalDirectionalBlock implements EntityBlock {

    /** Set by the client entrypoint: opens the fabricator screen for the block at the given position. */
    public static Consumer<BlockPos> openScreen = pos -> {};

    public static final BooleanProperty WORKING = BooleanProperty.create("working");
    /** How long the gantry runs after a craft (ticks). */
    public static final int WORK_TICKS = 60;

    public FabricatorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, net.minecraft.core.Direction.NORTH).setValue(WORKING, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, WORKING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) openScreen.accept(pos);
        else if (player instanceof net.minecraft.server.level.ServerPlayer sp) com.starhaven.guide.Hints.show(sp, "fabricator");
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return MachineShapes.get("fabricator", state.getValue(FACING));
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new com.starhaven.fabricator.FabricatorBlockEntity(pos, state);
    }

    /** A craft was made here: run the gantry for {@link #WORK_TICKS} (longer if crafts follow each other). */
    public static void startWork(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        if (!s.hasProperty(WORKING)) return;
        if (level.getBlockEntity(pos) instanceof com.starhaven.fabricator.FabricatorBlockEntity be) be.workUntil = level.getGameTime() + WORK_TICKS;
        if (!s.getValue(WORKING)) level.setBlock(pos, s.setValue(WORKING, true), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, s.getBlock(), WORK_TICKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WORKING)) return;
        long until = level.getBlockEntity(pos) instanceof com.starhaven.fabricator.FabricatorBlockEntity be ? be.workUntil : 0;
        if (level.getGameTime() < until) {
            level.scheduleTick(pos, this, (int) Math.max(1, until - level.getGameTime()));
            return;
        }
        level.setBlock(pos, state.setValue(WORKING, false), Block.UPDATE_CLIENTS);
    }

    /** Sparks at the tool head while it works (client only; the head position is the renderer's own path). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(WORKING)) return;
        double[] h = headPosition(level.getGameTime(), 0);
        double[] p = MachineShapes.localToWorld(state.getValue(FACING), h[0], 10, h[1]);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + p[0], pos.getY() + p[1], pos.getZ() + p[2], 0, 0.01, 0);
    }

    /**
     * Where the tool head is over the print bed at a moment of the work cycle: x and z in north-facing model pixels.
     * A raster over the print bed (batch b01 notes: gantry z 5..11.5, nozzle tip at y 10; head centre x 4.5..11.5, the full
     * bed, as the artist confirmed in r2 — it was 4.5..9.5 before): the bridge
     * steps back and forth along z (4.4 s), the head sweeps along x (1.5 s), as in the artist's animations. Shared by
     * the client renderer and the sparks.
     */
    public static double[] headPosition(long gameTime, float partial) {
        double t = (gameTime + partial) / 20.0;
        return new double[]{headX(t), headZ(t)};
    }

    /** Head x (px) at {@code t} seconds: it sweeps left -> right -> left over the bed. */
    public static double headX(double t) {
        double sweep = (t * 1.3) % 2.0;
        return 4.5 + 7 * (sweep < 1 ? smooth(sweep) : smooth(2 - sweep));
    }

    /** Bridge z (px) at {@code t} seconds: it steps front -> back -> front. */
    public static double headZ(double t) {
        double pass = (t * 0.45) % 2.0;
        return 5 + 6.5 * (pass < 1 ? smooth(pass) : smooth(2 - pass));
    }

    private static double smooth(double v) {
        return v * v * (3 - 2 * v);
    }
}
