package com.starhaven.halcyon;

import com.mojang.serialization.MapCodec;
import com.starhaven.block.HydroponicTrayBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The plants of the Halcyon worlds. Five behaviours cover all of them: ground plants (on the worlds' own soils, ash
 * and sand), crops (seeds on farmland, a Hydroponic Tray or Viridia's soil — they grow anywhere there is breathable
 * air, like Earth's crops), spirecane (a fast cane that grows upward like sugar cane), plants hanging from the
 * underside of Aetheris' islands, and plants that grow under water (Neridia's reefs).
 */
public final class HalcyonFlora {

    /** Soils every Halcyon ground plant accepts (data: {@code tags/block/halcyon_plantable.json}). */
    public static final TagKey<Block> PLANTABLE = TagKey.create(net.minecraft.core.registries.Registries.BLOCK,
        com.starhaven.Starhaven.id("halcyon_plantable"));

    private HalcyonFlora() {}

    private static final VoxelShape LOW = Block.box(2, 0, 2, 14, 10, 14);
    private static final VoxelShape TALL = Block.box(2, 0, 2, 14, 15, 14);

    /** A ground plant (no collision) on a Halcyon soil; optional particles drifting off it (spores, embers). */
    public static class Plant extends BushBlock {
        private final boolean tall;
        @Nullable private final Supplier<ParticleOptions> particle;
        private final int particleChance;

        public Plant(Properties p, boolean tall, @Nullable Supplier<ParticleOptions> particle, int particleChance) {
            super(p);
            this.tall = tall;
            this.particle = particle;
            this.particleChance = particleChance;
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.is(PLANTABLE) || state.is(BlockTags.DIRT);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return tall ? TALL : LOW;
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (particle != null && random.nextInt(particleChance) == 0) {
                level.addParticle(particle.get(), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6 + random.nextDouble() * 0.4,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, (random.nextDouble() - 0.5) * 0.02, 0.02, (random.nextDouble() - 0.5) * 0.02);
            }
        }
    }

    /** An alien crop: plant its seeds on farmland, a Hydroponic Tray or Viridia soil; harvest when fully grown. */
    public static class Crop extends CropBlock {
        private final Supplier<ItemLike> seeds;

        public Crop(Properties p, Supplier<ItemLike> seeds) {
            super(p);
            this.seeds = seeds;
        }

        @Override
        public MapCodec<? extends CropBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected ItemLike getBaseSeedId() {
            return seeds.get();
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return super.mayPlaceOn(state, level, pos) || state.is(HalcyonBlocks.VIRIDIA_SOIL);
        }
    }

    /**
     * Spirecane: a jointed gold-green cane that grows a block every few minutes up to six high, on Viridia soil or a
     * Hydroponic Tray (anywhere with breathable air). Cut it above the bottom joint and it grows back: the renewable
     * wood of Halcyon.
     */
    public static class Cane extends Block {
        public static final IntegerProperty AGE = BlockStateProperties.AGE_15;
        public static final int MAX_HEIGHT = 6;
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

        public Cane(Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(AGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AGE);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.isEmptyBlock(pos.above()) || !HydroponicTrayBlock.canGrow(level, pos)) return;
            int height = 1;
            while (height < MAX_HEIGHT && level.getBlockState(pos.below(height)).is(this)) height++;
            if (height >= MAX_HEIGHT) return;
            int age = state.getValue(AGE);
            // fast: a new joint every 6 random ticks (sugar cane needs 16)
            if (age >= 5) {
                level.setBlockAndUpdate(pos.above(), defaultBlockState());
                level.setBlock(pos, state.setValue(AGE, 0), Block.UPDATE_NONE);
            } else {
                level.setBlock(pos, state.setValue(AGE, age + 1), Block.UPDATE_NONE);
            }
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockState below = level.getBlockState(pos.below());
            return below.is(this) || below.is(HalcyonBlocks.VIRIDIA_SOIL) || below.is(BlockTags.DIRT)
                || below.getBlock() instanceof HydroponicTrayBlock;
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            if (!state.canSurvive(level, pos)) level.scheduleTick(pos, this, 1);
            return super.updateShape(state, dir, other, level, pos, otherPos);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) level.destroyBlock(pos, true);
        }
    }

    /** Hangs from the underside of a solid block (or from more of itself): Aetheris' skybells and driftvines. */
    public static class Hanging extends Block {
        private static final VoxelShape SHAPE = Block.box(3, 2, 3, 13, 16, 13);

        public Hanging(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }

        @Override
        protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            BlockState above = level.getBlockState(pos.above());
            return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            return dir == Direction.UP && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState()
                : super.updateShape(state, dir, other, level, pos, otherPos);
        }
    }

    /** Grows under water on a solid floor, like seagrass: Neridia's lantern kelp and tide fans. */
    public static class Underwater extends BushBlock implements LiquidBlockContainer {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);

        public Underwater(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP) && !state.is(Blocks.MAGMA_BLOCK);
        }

        @Override
        @Nullable
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            FluidState fluid = ctx.getLevel().getFluidState(ctx.getClickedPos());
            return fluid.is(FluidTags.WATER) && fluid.getAmount() == 8 ? super.getStateForPlacement(ctx) : null;
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos otherPos) {
            BlockState s = super.updateShape(state, dir, other, level, pos, otherPos);
            if (!s.isAir()) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
            return s;
        }

        @Override
        protected FluidState getFluidState(BlockState state) {
            return Fluids.WATER.getSource(false);
        }

        @Override
        public boolean canPlaceLiquid(@Nullable net.minecraft.world.entity.player.Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
            return false;
        }

        @Override
        public boolean placeLiquid(LevelAccessor level, BlockPos pos, BlockState state, FluidState fluid) {
            return false;
        }
    }

    /** Neridia's methane seep: a crust of fizzing methane hydrate. Breaking it releases the gas (no drop); a Methane
     *  Harvester within 3 blocks pumps fuel from it, like a Titan lake. */
    public static class Seep extends Block {
        public Seep(Properties p) {
            super(p);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(4) != 0) return;
            BlockPos up = pos.above();
            var p = level.getFluidState(up).is(FluidTags.WATER) ? net.minecraft.core.particles.ParticleTypes.BUBBLE_COLUMN_UP
                : net.minecraft.core.particles.ParticleTypes.BUBBLE_POP;
            level.addParticle(p, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.02, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                0, 0.04, 0);
        }
    }
}
