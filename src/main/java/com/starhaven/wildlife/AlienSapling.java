package com.starhaven.wildlife;

import com.mojang.serialization.MapCodec;
import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.wildlife.AlienFlora.Liking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Stage 7F: a sapling (or sprout, or spore) of an alien tree, so the alien woods are renewable anywhere: plant it on
 * dirt or grass (or its own world's soil), give it light it likes, and it grows like an oak sapling (two stages on
 * random ticks, about as fast; bone meal helps). It grows the same tree world generation makes on its world, only if
 * the space around is free — the tree's trunk never replaces anything solid and its crown only fills air. On an airless
 * world it needs breathable air like every plant.
 *
 * <p>The Glowwood sapling grows a small glowwood with a duskbloom crown; four of them in a 2×2 square grow a giant
 * glowwood, like a dark oak.
 */
public class AlienSapling extends BushBlock implements BonemealableBlock {

    public static final IntegerProperty STAGE = BlockStateProperties.STAGE;
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 12, 14);

    /** Grows the tree with its foot at {@code pos} (the sapling is already removed); true if a tree grew. */
    public interface Grower {
        boolean grow(ServerLevel level, BlockPos pos, RandomSource random, AlienSapling sapling);
    }

    private final Liking liking;
    private final Grower grower;
    /** Free space it needs above the sapling (blocks): trunk height and crown radius. */
    private final int needHeight, needRadius;

    public AlienSapling(Properties p, Liking liking, int needHeight, int needRadius, Grower grower) {
        super(p);
        this.liking = liking;
        this.grower = grower;
        this.needHeight = needHeight;
        this.needRadius = needRadius;
        registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
    }

    public Liking liking() {
        return liking;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return simpleCodec(p -> this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(STAGE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(com.starhaven.halcyon.HalcyonFlora.PLANTABLE)
            || state.is(com.starhaven.elysian.ElysianFlora.PLANTABLE) || state.is(com.starhaven.nyx.NyxFlora.PLANTABLE)
            || state.is(net.minecraft.world.level.block.Blocks.FARMLAND) || state.getBlock() instanceof HydroponicTrayBlock;
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return true;
    }

    /** Light and air it needs to grow (vanilla saplings need light 9; a shade-lover needs 9 or less). */
    public boolean canGrowHere(ServerLevel level, BlockPos pos) {
        if (!HydroponicTrayBlock.canGrow(level, pos)) return false;
        if (liking == Liking.SHADE) return level.getMaxLocalRawBrightness(pos) <= 9;
        if (level.getMaxLocalRawBrightness(pos.above()) < 9) return false;
        return AlienFlora.likes(level, pos, liking);
    }

    /** Why it cannot grow here (a message key under {@code message.starhaven.flora.}), or null. */
    @org.jetbrains.annotations.Nullable
    public String problem(ServerLevel level, BlockPos pos) {
        if (!HydroponicTrayBlock.canGrow(level, pos)) return "no_air";
        if (liking == Liking.SHADE) return level.getMaxLocalRawBrightness(pos) <= 9 ? null : "needs_shade";
        if (level.getMaxLocalRawBrightness(pos.above()) < 9) return "needs_light";
        return AlienFlora.likes(level, pos, liking) ? null : "needs_" + liking.key();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(7) == 0 && canGrowHere(level, pos)) advance(level, pos, state, random);
    }

    public void advance(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (state.getValue(STAGE) == 0) {
            level.setBlock(pos, state.cycle(STAGE), Block.UPDATE_NONE);
        } else {
            growTree(level, pos, state, random);
        }
    }

    /** Whether the space the tree needs is free: air (or plants, leaves, snow) in a box above the sapling. */
    public boolean roomFor(LevelReader level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-needRadius, 1, -needRadius), pos.offset(needRadius, needHeight, needRadius))) {
            BlockState s = level.getBlockState(p);
            if (!(s.isAir() || s.canBeReplaced() || s.is(BlockTags.LEAVES) || s.getBlock() instanceof AlienSapling)) return false;
        }
        return true;
    }

    public boolean growTree(ServerLevel level, BlockPos pos, BlockState state, RandomSource random) {
        if (!roomFor(level, pos)) return false;
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_NONE);
        boolean grown = grower.grow(level, pos, random, this);
        if (!grown || level.getBlockState(pos).isAir()) {
            level.setBlock(pos, state, Block.UPDATE_NONE);       // nothing grew: the sapling stays
            return false;
        }
        return true;
    }

    // ------------------------------------------------------------------ bone meal

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return level instanceof ServerLevel s && canGrowHere(s, pos) && random.nextFloat() < 0.45f;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        advance(level, pos, state, random);
    }
}
