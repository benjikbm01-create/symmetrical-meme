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
 * The telescope: from orbit, with nothing overhead, it studies the planet below. Earth orbit records how Earth's
 * magnetic field shelters it (knowledge only since radiation was removed; it used to unlock the retired Radiation
 * Shielding module); lunar orbit maps the surface and pinpoints the nearest
 * abandoned site you have not visited, as coordinates in the PDA.
 */
public final class Observatory {

    public static final String EARTH = "observation_earth";
    public static final String MOON = "observation_moon";
    public static final String MARS = "observation_mars";

    private Observatory() {}

    public static void observe(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (!Planets.isOrbit(level)) {
            player.displayClientMessage(Component.translatable("message.starhaven.telescope_ground").withStyle(ChatFormatting.GOLD), false);
            return;
        }
        // Stage 7H: an observation room's windows give the view a roof would otherwise take away
        if (!level.canSeeSky(pos.above()) && !com.starhaven.construction.RoomPurposes.has(level, pos,
            com.starhaven.construction.RoomPurposes.Purpose.OBSERVATION)) {
            player.displayClientMessage(Component.translatable("message.starhaven.telescope_blocked").withStyle(ChatFormatting.GOLD), false);
            return;
        }
        ModSounds.play(level, pos, ModSounds.SCANNER_SCAN, 0.8f, 0.8f);
        boolean earth = level.dimension().equals(Planets.EARTH_ORBIT_KEY);
        boolean mars = level.dimension().equals(Planets.MARS_ORBIT_KEY);
        String id = earth ? EARTH : mars ? MARS : MOON;
        boolean fresh = Discoveries.unlock(player, id);
        player.displayClientMessage(Component.translatable("observation.starhaven." + id + ".title").withStyle(ChatFormatting.AQUA), false);
        player.displayClientMessage(Component.translatable("observation.starhaven." + id + ".text").withStyle(ChatFormatting.GRAY), false);
        if (mars) {
            ServerLevel surface = level.getServer().getLevel(Planets.MARS_KEY);
            BlockPos site = null;
            if (surface != null) {
                for (int r = 1; r <= 6 && site == null; r++) {
                    com.starhaven.mars.MarsSites.Site s = com.starhaven.mars.MarsSites.nearest(surface.getSeed(), player.getBlockX(), player.getBlockZ(), r, null);
                    if (s != null && !Discoveries.knows(player, "mars_site_" + s.x() + "_" + s.z())) site = new BlockPos(s.x(), 0, s.z());
                }
            }
            if (site != null) {
                player.displayClientMessage(Component.translatable("observation.starhaven.site_mars", site.getX(), site.getZ())
                    .withStyle(ChatFormatting.YELLOW), false);
                com.starhaven.registry.ModAttachments.rememberSite(player, site);
            }
        } else if (!earth) {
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
