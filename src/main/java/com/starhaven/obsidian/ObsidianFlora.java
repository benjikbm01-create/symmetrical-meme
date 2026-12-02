package com.starhaven.obsidian;

import com.mojang.serialization.MapCodec;
import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Plants and special blocks of the Obsidian worlds. Three behaviours cover the plants: ground plants on the worlds' own
 * rock and soil ({@code obsidian_plantable}), the glass thorn of Infernum (it scratches whoever pushes through it), and
 * the static bloom of Tempest (it crackles while a storm is overhead). The magma fissure is Infernum's glowing crack:
 * hot underfoot, a source of radiant heat, the only place a Fissure Tap works.
 */
public final class ObsidianFlora {

    /** Soils every Obsidian ground plant accepts (data: {@code tags/block/obsidian_plantable.json}). */
    public static final TagKey<Block> PLANTABLE = TagKey.create(Registries.BLOCK, Starhaven.id("obsidian_plantable"));

    private ObsidianFlora() {}

    private static final VoxelShape LOW = Block.box(2, 0, 2, 14, 9, 14);
    private static final VoxelShape TALL = Block.box(2, 0, 2, 14, 15, 14);

    /** A ground plant (no collision) on Obsidian rock or soil; optional particles drifting off it. */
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
            if (particle != null && random.nextInt(particleChance) == 0) puff(level, pos, random, particle.get());
        }
    }

    static void puff(Level level, BlockPos pos, RandomSource random, ParticleOptions p) {
        level.addParticle(p, pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 0.5 + random.nextDouble() * 0.5,
            pos.getZ() + 0.2 + random.nextDouble() * 0.6, (random.nextDouble() - 0.5) * 0.02, 0.02, (random.nextDouble() - 0.5) * 0.02);
    }

    /** Tempest's static bloom: a faint glow at rest; while a storm is overhead it crackles with sparks. */
    public static class StaticBloom extends Plant {
        public StaticBloom(Properties p) {
            super(p, false, null, 1);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            float storm = TempestStorms.intensity(level.getGameTime());
            if (random.nextFloat() < 0.04f + 0.6f * storm) puff(level, pos, random, ParticleTypes.ELECTRIC_SPARK);
        }
    }

    /** Infernum's glass thorn: black volcanic-glass spines. Pushing through it scratches (like a berry bush, gentler). */
    public static class Thorn extends Plant {
        public Thorn(Properties p) {
            super(p, true, null, 1);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!(entity instanceof LivingEntity living) || entity instanceof com.starhaven.creature.Wildlife) return;
            entity.makeStuckInBlock(state, new Vec3(0.85, 0.75, 0.85));
            if (!level.isClientSide && (entity.xOld != entity.getX() || entity.zOld != entity.getZ())) {
                double dx = Math.abs(entity.getX() - entity.xOld), dz = Math.abs(entity.getZ() - entity.zOld);
                if (dx >= 0.003 || dz >= 0.003) living.hurt(level.damageSources().sweetBerryBush(), 0.5f);
            }
        }
    }

    /**
     * Infernum's magma fissure: a glowing crack in the basalt. Hot to stand on (like a magma block, unless sneaking or
     * heat-proof), it radiates heat around it ({@link InfernumHeat}) and powers a Fissure Tap. It is part of the world:
     * it cannot be mined (it would only be lava).
     */
    public static class Fissure extends Block {
        public Fissure(Properties p) {
            super(p);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!entity.isSteppingCarefully() && entity instanceof LivingEntity living && !living.fireImmune()
                && !(entity instanceof com.starhaven.creature.Wildlife)) {
                entity.hurt(level.damageSources().hotFloor(), 1.5f);
            }
            super.stepOn(level, pos, state, entity);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (!level.getBlockState(pos.above()).isAir()) return;
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + random.nextDouble(), pos.getY() + 1.02, pos.getZ() + random.nextDouble(),
                    0, 0.03, 0);
            }
            if (random.nextInt(12) == 0) {
                level.addParticle(ParticleTypes.LAVA, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0, 0);
            }
            if (random.nextInt(5) == 0) {
                level.addParticle(ParticleTypes.LARGE_SMOKE, pos.getX() + random.nextDouble(), pos.getY() + 1.1, pos.getZ() + random.nextDouble(),
                    0, 0.06, 0);
            }
        }
    }
}
