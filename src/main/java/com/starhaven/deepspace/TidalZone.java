package com.starhaven.deepspace;

import com.starhaven.guide.Hints;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Erebus' tidal zone (Stage 6H): the black hole lies far out along +X. The danger is a wall in space, marked in the
 * world by a line of red warning buoys at x {@value #ZONE_X} and announced first:
 * <ul>
 *   <li>x ≥ {@value #WARN_X}: <b>warning band</b> — the HUD says how far the zone is ({@code message...tidal_warn}),
 *       streaks of light run toward the hole, a hint explains the rule; nothing else happens;</li>
 *   <li>x ≥ {@value #ZONE_X}: <b>tidal zone</b> — the shear pushes you (or the craft you are in) back out toward the
 *       station at {@value #PUSH} blocks per tick, and on foot, after {@value #GRACE} seconds inside, it hurts
 *       ({@value #DAMAGE} damage every {@value #PERIOD} s) until you are out.</li>
 * </ul>
 * Nothing changes anywhere else; only players (and what they ride) are affected; nothing is saved.
 */
public final class TidalZone {

    public static final int WARN_X = 260, ZONE_X = 320, GRACE = 3, PERIOD = 2;
    public static final double PUSH = 0.35;
    public static final float DAMAGE = 2.0f;

    /** Seconds each player has spent in the zone (memory only). */
    private static final Map<UUID, Integer> INSIDE = new ConcurrentHashMap<>();

    private TidalZone() {}

    /** 0 = safe, 1 = warning band, 2 = tidal zone. */
    public static int band(double x) {
        return x >= ZONE_X ? 2 : x >= WARN_X ? 1 : 0;
    }

    /** Called every 10 ticks for each player at Erebus. */
    public static void tick(ServerLevel level, ServerPlayer p, boolean second) {
        if (p.isSpectator() || p.isCreative()) {
            INSIDE.remove(p.getUUID());
            return;
        }
        int band = band(p.getX());
        if (band == 0) {
            INSIDE.remove(p.getUUID());
            return;
        }
        Hints.show(p, "tidal_zone");
        for (int i = 0; i < 4; i++) {
            level.sendParticles(p, ParticleTypes.END_ROD, true, p.getX() + level.random.nextGaussian() * 6, p.getY() + level.random.nextGaussian() * 4,
                p.getZ() + level.random.nextGaussian() * 6, 0, 1.0, 0, 0, 0.6);
        }
        if (band == 1) {
            INSIDE.remove(p.getUUID());
            p.displayClientMessage(Component.translatable("message.starhaven.deep.tidal_warn", (int) Math.ceil(ZONE_X - p.getX()))
                .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        Entity root = p.getRootVehicle();
        root.push(-PUSH, 0, 0);
        root.hurtMarked = true;
        p.hurtMarked = true;
        p.displayClientMessage(Component.translatable("message.starhaven.deep.tidal_zone").withStyle(ChatFormatting.RED, ChatFormatting.BOLD), true);
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 80, 0, true, false, false));
        if (!second || p.getVehicle() != null) return;
        int s = INSIDE.merge(p.getUUID(), 1, Integer::sum);
        if (s > GRACE && (s - GRACE) % PERIOD == 0) p.hurt(level.damageSources().generic(), DAMAGE);
    }

    /** For tests: how long the player has been inside (seconds). */
    public static int secondsInside(ServerPlayer p) {
        return INSIDE.getOrDefault(p.getUUID(), 0);
    }
}
