package com.starhaven.nyx;

import com.starhaven.halcyon.HalcyonFlora;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The plants of the Nyx worlds, on the Halcyon plant behaviours (ground plants, hanging pods, water plants): Noctis'
 * lumenferns, shadeblooms, glimmershrooms and veilgrass, Glacius' frostblooms and Umbra's voidblooms and thistles grow on
 * their worlds' own ground (block tag {@code starhaven:nyx_plantable}) or ordinary dirt; glimmershrooms also on bare
 * stone, so the caverns glow too.
 */
public final class NyxFlora {

    public static final TagKey<Block> PLANTABLE = TagKey.create(Registries.BLOCK, com.starhaven.Starhaven.id("nyx_plantable"));

    private NyxFlora() {}

    /** A ground plant on a Nyx soil (or dirt); {@code onStone}: also on any solid stone (cave fungi). */
    public static class Plant extends HalcyonFlora.Plant {
        private final boolean onStone;

        public Plant(Properties p, boolean tall, @Nullable Supplier<ParticleOptions> particle, int particleChance, boolean onStone) {
            super(p, tall, particle, particleChance);
            this.onStone = onStone;
        }

        @Override
        protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
            if (state.is(PLANTABLE) || state.is(BlockTags.DIRT)) return true;
            return onStone && (state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(NyxBlocks.NOCTIS_STONE) || state.is(NyxBlocks.GLACIUS_ROCK))
                && state.isFaceSturdy(level, pos, Direction.UP);
        }
    }

    /** Warm geothermal rock: wisps of steam rise from it where the cold air touches. */
    public static class Steaming extends Block {
        public Steaming(Properties p) {
            super(p);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(6) != 0 || !level.getBlockState(pos.above()).isAir()) return;
            level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD,
                pos.getX() + 0.2 + random.nextDouble() * 0.6, pos.getY() + 1.05, pos.getZ() + 0.2 + random.nextDouble() * 0.6,
                0, 0.03 + random.nextDouble() * 0.03, 0);
        }
    }
}
