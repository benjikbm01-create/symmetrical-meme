package com.starhaven.survival;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.oxygen.OxygenReservoir;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** Where can a player breathe, and from which finite supply? */
public final class Breathing {

    public enum Air {
        /** The planet's own atmosphere (Earth). */
        ATMOSPHERE,
        /** A pressurised habitat module. */
        HABITAT,
        /** The sealed cockpit of a spacecraft whose cabin reservoir has oxygen. */
        COCKPIT,
        /** Inside a vessel whose life support has power and oxygen. */
        VESSEL,
        /** The sealed cab of a rover or exosuit with battery power and oxygen. */
        VEHICLE,
        /** An inflated emergency shelter with oxygen left. */
        SHELTER,
        /** Nothing to breathe. */
        VACUUM
    }

    private Breathing() {}

    public static Air air(Player player) {
        if (player.getVehicle() instanceof SkylarkEntity ship && ship.oxygen() > 0) return Air.COCKPIT;
        if (player.getVehicle() instanceof com.starhaven.vehicle.VehicleEntity v && v.lifeSupport()) return Air.VEHICLE;
        if (Planets.isInterior(player.level())) {
            if (player.level().isClientSide()) return Air.VESSEL;
            var v = vessel(player);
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

    @Nullable
    static com.starhaven.space.VesselRecord vessel(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        return com.starhaven.space.SpaceData.get(level.getServer())
            .vesselByCell(com.starhaven.space.VesselRecord.cellOf(player.blockPosition()));
    }

    /** The craft reservoir a seated player breathes from and tops the suit up from (ship, vehicle, vessel), or null. */
    @Nullable
    public static OxygenReservoir craft(Player player, Air air) {
        return switch (air) {
            case COCKPIT, VEHICLE -> player.getVehicle() instanceof OxygenReservoir r ? r : null;
            case VESSEL -> {
                var v = vessel(player);
                yield v == null ? null : v.reservoir();
            }
            default -> null;
        };
    }

    /** The air supply around the player, for the HUD: {oxygen, capacity}, or null when there is none to show. */
    @Nullable
    public static int[] supply(Player player, Air air) {
        if (!(player.level() instanceof ServerLevel level)) return null;
        switch (air) {
            case COCKPIT, VEHICLE, VESSEL -> {
                OxygenReservoir r = craft(player, air);
                return r == null ? null : new int[]{r.oxygen(), r.oxygenCapacity()};
            }
            case HABITAT -> {
                HabitatManager habitats = HabitatManager.get(level);
                HabitatModule m = habitats.interiorAt(BlockPos.containing(player.getEyePosition()));
                if (m == null) return null;
                var habitat = habitats.habitat(m);
                return new int[]{habitats.oxygen(habitat), habitats.airCapacity(habitat)};
            }
            case SHELTER -> {
                int o = com.starhaven.explore.ShelterCoreBlockEntity.oxygenAround(level, player);
                return new int[]{o, com.starhaven.explore.ShelterPackItem.capacity()};
            }
            default -> {
                // a seated player whose craft has run dry still sees the empty gauge
                if (player.getVehicle() instanceof OxygenReservoir r) return new int[]{r.oxygen(), r.oxygenCapacity()};
                return null;
            }
        }
    }
}
