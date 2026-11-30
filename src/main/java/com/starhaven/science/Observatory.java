package com.starhaven.science;

import com.starhaven.discovery.Discoveries;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The telescope: from orbit, with nothing overhead, it studies the planet below. Earth orbit reveals how Earth's
 * magnetic field shields it (unlocking radiation shielding); lunar orbit maps the surface and pinpoints the nearest
 * abandoned site you have not visited, as coordinates in the PDA.
 */
public final class Observatory {

    public static final String EARTH = "observation_earth";
    public static final String MOON = "observation_moon";

    private Observatory() {}

    public static void observe(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (!Planets.isOrbit(level)) {
            player.displayClientMessage(Component.translatable("message.starhaven.telescope_ground").withStyle(ChatFormatting.GOLD), false);
            return;
        }
        if (!level.canSeeSky(pos.above())) {
            player.displayClientMessage(Component.translatable("message.starhaven.telescope_blocked").withStyle(ChatFormatting.GOLD), false);
            return;
        }
        ModSounds.play(level, pos, ModSounds.SCANNER_SCAN, 0.8f, 0.8f);
        boolean earth = level.dimension().equals(Planets.EARTH_ORBIT_KEY);
        String id = earth ? EARTH : MOON;
        boolean fresh = Discoveries.unlock(player, id);
        player.displayClientMessage(Component.translatable("observation.starhaven." + id + ".title").withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.translatable("observation.starhaven." + id + ".text").withStyle(ChatFormatting.GRAY), false);
        if (!earth) {
            BlockPos site = Sites.nearestUnvisited(level.getServer(), player);
            if (site != null) {
                player.displayClientMessage(Component.translatable("observation.starhaven.site", site.getX(), site.getZ())
                    .withStyle(ChatFormatting.YELLOW), false);
                com.starhaven.registry.ModAttachments.rememberSite(player, site);
            } else {
                player.displayClientMessage(Component.translatable("observation.starhaven.no_site").withStyle(ChatFormatting.GRAY), false);
            }
        }
        if (fresh) {
            ModSounds.play(level, pos, ModSounds.DISCOVERY, 1f, 1f);
            player.displayClientMessage(Component.translatable("observation.starhaven." + id + ".unlocks").withStyle(ChatFormatting.GREEN), false);
        }
    }
}
