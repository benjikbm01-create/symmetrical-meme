package com.starhaven.survival;

import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 5 dynamic hazards: dangers that change with place and time, so preparation lowers the risk without making it
 * a single equipment check. Each one announces itself, says what protects you and when it ends.
 * <ul>
 * <li><b>Jovian radiation storms</b> — every 40 minutes of server time the magnetosphere flares for 3 minutes
 *     (a 60 s warning first) in Jupiter orbit and on Europa's surface: outside a lined habitat, a sealed craft or
 *     Europa's ice and water, the radiation dose builds four times as fast. Deterministic, so everyone sees the same
 *     storm and the PDA can tell how long it lasts.</li>
 * <li><b>Venus pressure by depth</b> — the air gets heavier the lower you go: with no Pressure Layer you are only safe
 *     on the high tessera (y ≥ 96); with it, down to y 52; below that, in the deepest rifts and on the lava plains,
 *     even the layer is strained (slow damage). The HUD says which.</li>
 * <li><b>Enceladus geysers</b> — standing on a vent: the ground trembles 3 s before it erupts (message + sound),
 *     then the plume throws you up and the cold bites. Step aside and it is a spectacle, not a danger.</li>
 * </ul>
 */
public final class Hazards {

    /** Storm cycle (ticks): a storm every 40 min of server time, 3 min long, announced 60 s before. */
    public static final int STORM_CYCLE = 48_000, STORM_LENGTH = 3_600, STORM_WARNING = 1_200, STORM_OFFSET = 30_000;
    public static final int VENUS_SAFE_BARE = 96, VENUS_SAFE_LAYER = 52;

    private Hazards() {}

    // ------------------------------------------------------------------ Jupiter

    /** Ticks into the storm cycle: storms run from 0 to STORM_LENGTH. */
    static long stormPhase(MinecraftServer server) {
        return Math.floorMod(server.overworld().getGameTime() + STORM_OFFSET, (long) STORM_CYCLE);
    }

    public static boolean jovianStorm(MinecraftServer server) {
        if (!com.starhaven.environment.EnvironmentEvents.enabled(server.overworld())) return false;   // Stage 7H game rule
        return stormPhase(server) < STORM_LENGTH;
    }

    public static boolean inJovianSpace(ServerLevel level) {
        return level.dimension().equals(Planets.JUPITER_ORBIT_KEY) || level.dimension().equals(Planets.EUROPA_KEY);
    }

    /** Warning, start and end messages for everyone in the Jupiter system (called once a second). */
    public static void stormNotices(MinecraftServer server) {
        if (!com.starhaven.environment.EnvironmentEvents.enabled(server.overworld())) return;   // Stage 7H game rule
        long phase = stormPhase(server);
        String key = null;
        if (phase >= STORM_CYCLE - STORM_WARNING && phase < STORM_CYCLE - STORM_WARNING + 20) key = "message.starhaven.jovian_storm_warning";
        else if (phase < 20) key = "message.starhaven.jovian_storm_start";
        else if (phase >= STORM_LENGTH && phase < STORM_LENGTH + 20) key = "message.starhaven.jovian_storm_end";
        if (key == null) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!inJovianSpace(p.serverLevel())) continue;
            p.displayClientMessage(Component.translatable(key).withStyle(key.endsWith("end") ? ChatFormatting.AQUA : ChatFormatting.GOLD), false);
            if (!key.endsWith("end")) p.playNotifySound(ModSounds.OXYGEN_LOW, SoundSource.PLAYERS, 0.6f, 0.6f);
            com.starhaven.guide.Hints.show(p, "jovian_storm");
        }
    }

    /** Dose multiplier for a player during a storm (1 when there is none or they are sheltered). */
    public static int stormMultiplier(ServerPlayer player, Breathing.Air air) {
        if (!inJovianSpace(player.serverLevel()) || !jovianStorm(player.server)) return 1;
        if (air != Breathing.Air.VACUUM) return 1;                       // a craft, a lined habitat (handled by the caller)
        if (player.isUnderWater()) return 1;                             // Europa's ocean shields
        if (player.level().dimension().equals(Planets.EUROPA_KEY) && !player.level().canSeeSky(player.blockPosition().above())) return 1;
        return 4;
    }

    // ------------------------------------------------------------------ Venus

    /** 0 = safe, 1 = the bare suit is crushed (needs the layer), 2 = even the layer is strained. */
    public static int venusPressure(ServerPlayer player, boolean layer) {
        double y = player.getY();
        if (y >= VENUS_SAFE_BARE) return 0;
        if (!layer) return 1;
        return y >= VENUS_SAFE_LAYER ? 0 : 2;
    }

    // ------------------------------------------------------------------ Enceladus

    /** Called every tick for players on Enceladus: warns on a vent about to erupt, throws them when it does. */
    public static void geysers(ServerPlayer player) {
        if (player.isSpectator() || player.isCreative() || player.getVehicle() != null) return;
        ServerLevel level = player.serverLevel();
        BlockPos feet = player.blockPosition();
        long now = level.getGameTime();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -2; dy <= 0; dy++) {
            BlockPos p = feet.offset(dx, dy, dz);
            if (!level.getBlockState(p).is(ModBlocks.GEYSER_VENT)) continue;
            long phase = com.starhaven.destination.GeyserVentBlock.phase(now, p);
            if (phase == 340) {   // 3 s before the 400-tick cycle restarts at the eruption
                player.displayClientMessage(Component.translatable("message.starhaven.geyser_warning").withStyle(ChatFormatting.GOLD), true);
                level.playSound(null, p, ModSounds.ENGINE_ROAR, SoundSource.BLOCKS, 0.6f, 0.5f);
                com.starhaven.guide.Hints.show(player, "geyser_danger");
            } else if (phase < 60 && phase % 10 == 0) {
                Vec3 v = player.getDeltaMovement();
                player.setDeltaMovement(v.x * 0.5, Math.max(v.y, 1.1), v.z * 0.5);
                player.hurtMarked = true;
                player.hurt(player.damageSources().freeze(), 1.5f);
                player.displayClientMessage(Component.translatable("message.starhaven.geyser_hit").withStyle(ChatFormatting.RED), true);
            }
            return;
        }
    }
}
