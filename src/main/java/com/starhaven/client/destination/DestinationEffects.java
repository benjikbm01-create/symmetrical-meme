package com.starhaven.client.destination;

import com.starhaven.destination.GeyserVentBlock;
import com.starhaven.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;

/** Client-side effects of Stage 4 places: geyser plumes. */
public final class DestinationEffects {

    private DestinationEffects() {}

    public static void init() {
        GeyserVentBlock.clientEffects = DestinationEffects::geyser;
    }

    private static void geyser(Level level, BlockPos pos) {
        long t = GeyserVentBlock.phase(level.getGameTime(), pos);
        if (t >= 60 || !level.getBlockState(pos.above()).isAir()) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.distanceToSqr(pos.getCenter()) > 96 * 96) return;
        RandomSource random = level.random;
        double x = pos.getX() + 0.5, y = pos.getY() + 1.0, z = pos.getZ() + 0.5;
        float strength = t < 10 ? t / 10f : t > 45 ? (60 - t) / 15f : 1f;
        int n = Math.round(4 * strength) + 1;
        for (int i = 0; i < n; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.CLOUD, x + (random.nextDouble() - 0.5) * 0.7, y, z + (random.nextDouble() - 0.5) * 0.7,
                (random.nextDouble() - 0.5) * 0.06, (0.7 + random.nextDouble() * 0.6) * strength, (random.nextDouble() - 0.5) * 0.06);
        }
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.SNOWFLAKE, x, y + 1, z, (random.nextDouble() - 0.5) * 0.3, 0.5, (random.nextDouble() - 0.5) * 0.3);
        if (t == 0) level.playLocalSound(x, y, z, ModSounds.GEYSER_BURST, SoundSource.AMBIENT, 1.4f, 0.9f + random.nextFloat() * 0.2f, false);
    }
}
