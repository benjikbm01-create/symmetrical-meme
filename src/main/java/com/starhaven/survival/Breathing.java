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
        /** Inside a vessel whose life support has power. */
        VESSEL,
        /** The sealed cab of a rover or exosuit with battery power. */
        VEHICLE,
        /** An inflated emergency shelter with oxygen left. */
        SHELTER,
        /** Nothing to breathe. */
        VACUUM
    }

    private Breathing() {}

    public static Air air(Player player) {
        if (player.getVehicle() instanceof SkylarkEntity) return Air.COCKPIT;
        if (player.getVehicle() instanceof com.starhaven.vehicle.VehicleEntity v) {
            if (v.lifeSupport()) return Air.VEHICLE;
        }
        if (Planets.isInterior(player.level())) {
            if (player.level().isClientSide()) return Air.VESSEL;
            var v = com.starhaven.space.SpaceData.get(((ServerLevel) player.level()).getServer())
                .vesselByCell(com.starhaven.space.VesselRecord.cellOf(player.blockPosition()));
            return v != null && v.lifeSupportOnline() ? Air.VESSEL : Air.VACUUM;
        }
        if (Planets.breathable(player.level())) return Air.ATMOSPHERE;
        if (player.level() instanceof ServerLevel level && HabitatManager.get(level).isBreathable(level, BlockPos.containing(player.getEyePosition()))) {
            return Air.HABITAT;
        }
        if (player.level() instanceof ServerLevel level && com.starhaven.explore.ShelterCoreBlockEntity.shelters(level, player)) {
            return Air.SHELTER;
        }
        return Air.VACUUM;
    }
}
