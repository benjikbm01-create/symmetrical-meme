package com.starhaven.destination;

import com.mojang.serialization.MapCodec;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hydrothermal vents (Europa's sea floor) and geyser vents (Enceladus' tiger stripes). Purely visual and audible on the
 * client (particles and sound only for vents near a player: no server ticking, no entities), so a field of them is
 * free to run. Geysers burst on a slow cycle shared by every vent of the same column, so plumes look coherent.
 */
public class VentBlock extends Block {

    public enum Kind { HYDROTHERMAL, GEYSER }

    private final Kind kind;

    public VentBlock(Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(p -> new VentBlock(kind, p));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        if (kind == Kind.HYDROTHERMAL) {
            if (!level.getFluidState(pos.above()).isEmpty()) {
                for (int i = 0; i < 3; i++) {
                    level.addParticle(ParticleTypes.BUBBLE_COLUMN_UP, x + (random.nextDouble() - 0.5) * 0.4, y, z + (random.nextDouble() - 0.5) * 0.4, 0, 0.3, 0);
                }
                if (random.nextInt(4) == 0) level.addParticle(ParticleTypes.LARGE_SMOKE, x, y + 0.2, z, 0, 0.05, 0);
            }
            return;
        }
        // geysers erupt from their block entity's client tick (see GeyserVentBlockEntity)
    }
}
