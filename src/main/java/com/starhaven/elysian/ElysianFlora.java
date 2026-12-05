package com.starhaven.elysian;

import com.mojang.serialization.MapCodec;
import com.starhaven.block.HydroponicTrayBlock;
import com.starhaven.creature.Wildlife;
import com.starhaven.halcyon.HalcyonFlora;
import com.starhaven.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The plants and soft natural blocks of the Elysian worlds. Halcyon's hanging and underwater plant behaviours are
 * reused as they are ({@link HalcyonFlora.Hanging}, {@link HalcyonFlora.Underwater}); new here:
 * <ul>
 *   <li>{@link Plant}: a ground plant on an Elysian soil, sand, dirt or a Hydroponic Tray;</li>
 *   <li>{@link Crop}: the three land crops, each with its world's condition (gossamer needs daylight from the sky,
 *       sweetglow ripens only in shade or at night; all need breathable air like every crop);</li>
 *   <li>{@link WaterCrop}: seagrape, Pelagia's marine crop: grows under water on any solid floor (no air needed);</li>
 *   <li>{@link Glowcap}: Aurora's cave fungus, which spreads slowly in the dark (the cultivated source of biolume);</li>
 *   <li>{@link Stinging}: Pelagia's tidebloom, which stings bare skin (a suit's chestplate protects);</li>
 *   <li>{@link Canopy}: the leaves of the Elysian trees (no decay: they are placed whole by world generation);</li>
 *   <li>{@link Cloud}: Zephyria's cloud banks, without collision, which cushion anything falling through them.</li>
 * </ul>
 */
public final class ElysianFlora {

    /** Soils every Elysian ground plant accepts (data: {@code tags/block/elysian_plantable.json}). */
    public static final TagKey<Block> PLANTABLE = TagKey.create(Registries.BLOCK, com.starhaven.Starhaven.id("elysian_plantable"));

    private ElysianFlora() {}

    private static final VoxelShape LOW = Block.box(2, 0, 2, 14, 10, 14);
    private static final VoxelShape TALL = Block.box(2, 0, 2, 14, 15, 14);

    /** A ground plant (no collision) on an Elysian soil; optional particles drifting off it. */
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
            return state.is(PLANTABLE) || state.is(BlockTags.DIRT) || state.getBlock() instanceof HydroponicTrayBlock;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            Vec3 o = state.getOffset(level, pos);
            return (tall ? TALL : LOW).move(o.x, o.y, o.z);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (particle != null && random.nextInt(particleChance) == 0) {
                level.addParticle(particle.get(), pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.6 + random.nextDouble() * 0.4,
                    pos.getZ() + 0.2 + random.nextDouble() * 0.6, (random.nextDouble() - 0.5) * 0.02, 0.03, (random.nextDouble() - 0.5) * 0.02);
            }
        }
    }

    /** What a crop needs besides breathable air. */
    public enum Need {
        NONE,
        /** Daylight straight from the sky (open air or under glass). */
        SKY,
        /** Shade: it ripens at night or where daylight is weak (sky light 9 or less). */
        SHADE
    }

    /** An alien crop: seeds on farmland, a Hydroponic Tray or an Elysian soil; harvest when fully grown. */
    public static class Crop extends CropBlock {
        private final Supplier<ItemLike> seeds;
        private Need need = Need.NONE;

        public Crop(Properties p, Supplier<ItemLike> seeds) {
            super(p);
            this.seeds = seeds;
        }

        public Crop needs(Need n) {
            this.need = n;
            return this;
        }

        public Need need() {
            return need;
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
            return super.mayPlaceOn(state, level, pos) || state.is(ElysianBlocks.AURORA_TURF) || state.is(ElysianBlocks.AURORA_SOIL)
                || state.is(ElysianBlocks.ZEPHYR_TURF) || state.is(ElysianBlocks.ZEPHYR_SOIL);
        }

        /** Whether this crop's own condition holds at {@code pos} (air is checked separately, for every crop). */
        public boolean conditionMet(ServerLevel level, BlockPos pos) {
            return switch (need) {
                case NONE -> true;
                case SKY -> openSky(level, pos) && level.isDay();
                case SHADE -> !level.isDay() || level.getBrightness(LightLayer.SKY, pos) - level.getSkyDarken() <= 9;
            };
        }

        /** Nothing above that stops daylight (glass and leaves-free air let it through), up to the column's top. */
        public static boolean openSky(LevelReader level, BlockPos pos) {
            int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
            BlockPos.MutableBlockPos m = pos.mutable();
            for (int y = pos.getY() + 1; y < top; y++) {
                m.setY(y);
                if (level.getBlockState(m).getLightBlock(level, m) > 0) return false;
            }
            return true;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!conditionMet(level, pos)) return;
            super.randomTick(state, level, pos, random);
        }
    }

    /**
     * Seagrape: Pelagia's marine crop. Plant a cutting under water on any solid floor; it grows in four stages without
     * needing air (it is a sea plant), only water. Ripe, it drops grapes and new cuttings.
     */
    public static class WaterCrop extends HalcyonFlora.Underwater {
        public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
        public static final int MAX_AGE = 3;

        public WaterCrop(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AGE, 0));
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AGE);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return state.getValue(AGE) < MAX_AGE;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(AGE) < MAX_AGE && random.nextInt(5) == 0 && level.getFluidState(pos.above()).is(FluidTags.WATER)) {
                level.setBlock(pos, state.setValue(AGE, state.getValue(AGE) + 1), 2);
            }
        }

        public BlockState ripe() {
            return defaultBlockState().setValue(AGE, MAX_AGE);
        }
    }

    /**
     * Glowcap: a glowing cave fungus of Aurora. It lives on solid rock or soil and, out of the sun (sky light below 8:
     * caves, under thick canopy, inside a habitat), slowly spreads to free spots nearby, at most five in a 9x9x5 patch.
     * Breaking one gives biolume; shears or silk touch take the cap itself for transplanting.
     */
    public static class Glowcap extends BushBlock {
        private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 9, 13);

        public Glowcap(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            Vec3 o = state.getOffset(level, pos);
            return SHAPE.move(o.x, o.y, o.z);
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            return state.isFaceSturdy(level, pos, Direction.UP) || state.getBlock() instanceof HydroponicTrayBlock;
        }

        public static boolean shaded(LevelReader level, BlockPos pos) {
            return level.getBrightness(LightLayer.SKY, pos) < 8;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(20) != 0 || !shaded(level, pos)) return;
            int near = 0;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -1, -4), pos.offset(4, 1, 4))) {
                if (level.getBlockState(p).is(this) && ++near >= 5) return;
            }
            BlockPos t = pos.offset(random.nextInt(3) - 1, random.nextInt(2) - random.nextInt(2), random.nextInt(3) - 1);
            if (level.isEmptyBlock(t) && shaded(level, t) && defaultBlockState().canSurvive(level, t)) {
                level.setBlock(t, defaultBlockState(), 2);
            }
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(12) == 0) {
                level.addParticle(net.minecraft.core.particles.ParticleTypes.GLOW, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 0.5, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.01, 0);
            }
        }
    }

    /**
     * Brightkelp: a sunlit reef plant that spreads slowly over the sea floor (a free, watered, sturdy spot within a
     * block or two, at most four in a 7x7 patch): the renewable source of the Reef Tonic.
     */
    public static class Spreading extends HalcyonFlora.Underwater {
        public Spreading(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState state) {
            return true;
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (random.nextInt(12) != 0) return;
            int near = 0;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -1, -3), pos.offset(3, 1, 3))) {
                if (level.getBlockState(p).is(this) && ++near >= 4) return;
            }
            BlockPos t = pos.offset(random.nextInt(5) - 2, random.nextInt(3) - 1, random.nextInt(5) - 2);
            if (level.getBlockState(t).is(net.minecraft.world.level.block.Blocks.WATER) && level.getFluidState(t).isSource()
                && level.getBlockState(t.below()).isFaceSturdy(level, t.below(), Direction.UP)) {
                level.setBlock(t, defaultBlockState(), 2);
            }
        }
    }

    /** Tidebloom: a glowing anemone of Pelagia's reefs. Its tentacles sting bare skin; a spacesuit chestplate stops them. */
    public static class Stinging extends HalcyonFlora.Underwater {
        public Stinging(Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends BushBlock> codec() {
            return simpleCodec(p -> this);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (level.isClientSide || !(entity instanceof LivingEntity living) || entity instanceof Wildlife) return;
            if (com.starhaven.survival.Suits.isSuitPiece(living.getItemBySlot(EquipmentSlot.CHEST), EquipmentSlot.CHEST)) return;
            if (living.hasEffect(MobEffects.POISON) || level.random.nextInt(3) != 0) return;
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
            if (living instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.starhaven.tidebloom_sting").withStyle(ChatFormatting.GOLD), true);
                com.starhaven.guide.Hints.show(p, "pelagia_sting");
            }
        }
    }

    /** Leaves of the Elysian trees: like leaves (see-through, soft, burnable) but they never decay. */
    public static class Canopy extends Block {
        public Canopy(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 0.2f;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return false;
        }

        @Override
        protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 1;
        }
    }

    /**
     * Zephyria's cloud bank: soft white vapour drifting between the levels. It has no shape (you walk and build
     * through it; a block placed in it replaces it) and it cushions a fall: anything dropping through it is slowed
     * hard and its fall forgiven.
     */
    public static class Cloud extends Block {
        public Cloud(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Shapes.empty();
        }

        @Override
        protected boolean skipRendering(BlockState state, BlockState other, Direction dir) {
            return other.is(this) || super.skipRendering(state, other, dir);
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0f;
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            Vec3 v = entity.getDeltaMovement();
            if (v.y < -0.12) {
                entity.setDeltaMovement(v.x * 0.9, v.y * 0.55, v.z * 0.9);
            }
            entity.resetFallDistance();
        }
    }
}
