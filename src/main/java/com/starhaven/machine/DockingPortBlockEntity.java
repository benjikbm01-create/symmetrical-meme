package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModSounds;
import com.starhaven.space.Dock;
import com.starhaven.space.Docks;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Docking Port: spacecraft arrive automatically on the pad in front of it. Connected Fuel Storage Tanks (within 8
 * blocks) refuel docked ships on request; with power, it charges a docked vessel's batteries (up to 50 E/t). On an
 * oxygen network (the station's hull, an oxygen pipe or tank) it fills a docked craft's breathing-air reservoir.
 */
public class DockingPortBlockEntity extends PoweredBlockEntity implements com.starhaven.oxygen.OxygenNode {

    public static final int CHARGE_PER_TICK = 50;

    private long gridGen, gridUse;
    private int tankFuel, tankCount;
    private boolean charging;
    private int airDelivered;

    @Override public int o2Stored() { return 0; }
    @Override public int o2Capacity() { return 0; }
    @Override public int o2Take(int amount) { return 0; }
    @Override public int o2Put(int amount) { return 0; }

    public int airDelivered() {
        return airDelivered;
    }

    public DockingPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DOCKING_PORT, pos, state);
    }

    @Nullable
    public Dock dock() {
        if (!(level instanceof ServerLevel server)) return null;
        return SpaceData.get(server.getServer()).dockAt(server.dimension(), worldPosition);
    }

    /** Registers the port if it is not known yet (placed by hand, by a station kit, or loaded from an old world). */
    public Dock ensureRegistered(@Nullable String name) {
        ServerLevel server = (ServerLevel) level;
        SpaceData data = SpaceData.get(server.getServer());
        Dock d = data.dockAt(server.dimension(), worldPosition);
        if (d != null) return d;
        Direction facing = getBlockState().getValue(com.starhaven.block.MachineBlock.FACING);
        int station = -1;
        String orbit = Planets.of(server.dimension()).filter(p -> p.orbit()).map(p -> p.id()).orElse(null);
        if (orbit != null) {
            Station s = data.nearestStation(orbit, worldPosition);
            if (s != null && s.centre.distSqr(worldPosition) < 200 * 200) station = s.id;
        }
        String n = name != null ? name : station >= 0 ? "Dock " + (data.docksOf(station).size() + 1) : "Dock " + (data.docks().size() + 1);
        return data.addDock(n, server.dimension(), worldPosition, facing, station);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        gridGen = grid.generation();
        gridUse = grid.consumption();
        if ((level.getGameTime() + pos.asLong()) % 20 != 0 && !charging) return;
        Dock dock = ensureRegistered(null);
        charging = false;
        VesselRecord vessel = Docks.vesselAt(level, dock);
        if (vessel != null && vessel.energy < vessel.stats().energyCapacity() && grid.canDraw(CHARGE_PER_TICK)) {
            long got = grid.draw(CHARGE_PER_TICK);
            vessel.energy = (int) Math.min(vessel.stats().energyCapacity(), vessel.energy + got);
            charging = got > 0;
            if (charging && level.getGameTime() % 100 == 0) ModSounds.play(level, pos, ModSounds.CHARGING, 0.3f, 1f);
        }
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            // breathing air for the docked craft, from the oxygen network this port sits on
            airDelivered = 0;
            com.starhaven.oxygen.OxygenReservoir craft = vessel != null ? vessel.reservoir() : Docks.shuttleAt(level, dock);
            // (not at an Odyssey's hangar bay: its deck network is the ship's air, which only the bay's switched service moves)
            if (craft != null && craft.oxygenRoom() > 0 && dock.vessel < 0) {
                var o2 = com.starhaven.oxygen.OxygenGrids.of(level).gridAt(level, pos);
                o2.beginTick(level.getGameTime());
                airDelivered = com.starhaven.oxygen.OxygenTransfers.toReservoir(o2, craft, com.starhaven.config.StarhavenConfig.DOCK_RATE.get());
                if (airDelivered > 0 && vessel != null) SpaceData.get(level.getServer()).touch();
            }
            var tanks = Docks.tanks(level, pos);
            tankCount = tanks.size();
            tankFuel = Docks.fuelIn(tanks);
            if (dock.fuelSeen != tankFuel) {
                dock.fuelSeen = tankFuel;
                SpaceData.get(level.getServer()).touch();
            }
            if (dock.vessel >= 0) com.starhaven.odyssey.BayService.tick(level, dock);   // Stage 6: a hangar bay's service
            com.starhaven.construction.StationServices.repairTick(level, pos, dock, vessel, Docks.shuttleAt(level, dock), grid);   // 7H
            boolean docked = vessel != null || Docks.shuttleAt(level, dock) != null;
            setLit(docked);
        }
    }

    public int tankFuel() {
        return tankFuel;
    }

    public int tankCount() {
        return tankCount;
    }

    public boolean charging() {
        return charging;
    }

    public long gridGeneration() {
        return gridGen;
    }

    public long gridUse() {
        return gridUse;
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.dock", tankCount, String.format("%,d", tankFuel)).withStyle(ChatFormatting.AQUA);
    }
}
