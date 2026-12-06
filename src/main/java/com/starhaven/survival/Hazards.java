package com.starhaven.survival;

import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/**
 * Stage 5 dynamic hazards: dangers that change with place and time, so preparation lowers the risk without making it
 * a single equipment check. Each one announces itself, says what protects you and when it ends.
 * <ul>
 * <li><b>Venus pressure by depth</b> — the air gets heavier the lower you go: with no Pressure Layer you are only safe
 *     on the high tessera (y ≥ 96); with it, down to y 52; below that, in the deepest rifts and on the lava plains,
 *     even the layer is strained (slow damage). The HUD says which.</li>
 * <li><b>Enceladus geysers</b> — standing on a vent: the ground trembles 3 s before it erupts (message + sound),
 *     then the plume throws you up and the cold bites. Step aside and it is a spectacle, not a danger.</li>
 * </ul>
 * The Jovian radiation storms of Stage 5 were removed with radiation (DECISIONS 112): their only effect was a faster dose.
 */
public final class Hazards {

    public static final int VENUS_SAFE_BARE = 96, VENUS_SAFE_LAYER = 52;

    private Hazards() {}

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
