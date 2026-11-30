package com.starhaven.space;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleType;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/**
 * Founding a station: an Orbital Station Kit unfolds into a 15×15 foundation deck (the station's permanent core) with
 * one docking port on its north edge. Everything else — rooms, power, air — the player builds.
 */
public final class Stations {

    private Stations() {}

    /** Creates the station and its core, returns the dock the founding ship parks at. */
    public static Dock found(ServerLevel orbit, Planet planet, String name) {
        SpaceData data = SpaceData.get(orbit.getServer());
        Station station = data.createStation(planet.id(), name, orbit.getGameTime());
        BlockPos c = station.centre;
        BlockPos min = c.offset(-7, 0, -7);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) orbit.getChunk((c.getX() >> 4) + dx, (c.getZ() >> 4) + dz);
        HabitatModule deck = HabitatBuilder.buildFree(orbit, ModuleType.FOUNDATION, 0, min);
        deck.locked = true;
        HabitatManager.get(orbit).setDirty();
        BlockPos portPos = c.offset(0, 1, -7);
        orbit.setBlockAndUpdate(portPos, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        Dock dock = data.addDock("Main Dock", orbit.dimension(), portPos, Direction.SOUTH, station.id);
        Starhaven.LOG.info("[station] founded '{}' (#{}) in {} at {}", name, station.id, planet.id(), c);
        return dock;
    }

    /** Default name for a new station: the kit's custom name, else "Station N". */
    public static String defaultName(SpaceData data) {
        return "Station " + (data.stations().size() + 1);
    }
}
