package com.starhaven.survival;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

/** Where can a player breathe? */
public final class Breathing {

    public enum Air {
        /** The planet's own atmosphere (Earth). */
        ATMOSPHERE,
        /** A pressurised habitat module. */
        HABITAT,
        /** The sealed cockpit of a spacecraft. */
        COCKPIT,
        /** Nothing to breathe. */
        VACUUM
    }

    private Breathing() {}

    public static Air air(Player player) {
        if (player.getVehicle() instanceof SkylarkEntity) return Air.COCKPIT;
        if (Planets.breathable(player.level())) return Air.ATMOSPHERE;
        if (player.level() instanceof ServerLevel level && HabitatManager.get(level).isBreathable(level, BlockPos.containing(player.getEyePosition()))) {
            return Air.HABITAT;
        }
        return Air.VACUUM;
    }
}
