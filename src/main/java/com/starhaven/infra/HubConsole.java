package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.advancement.Milestones;
import com.starhaven.block.MachineBlock;
import com.starhaven.capstone.Capstones;
import com.starhaven.guide.Hints;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Station;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Hub Console (Stage 6I): turns a player-built orbital station into a transportation hub. It registers the hub (one per
 * station), keeps the register's "as last seen" figures fresh while loaded, counts the facilities around it, and, while
 * its service is switched on, tops up the Odyssey moored beside it from the station's own tanks and power grid. Nothing
 * happens while the station is unloaded.
 */
public class HubConsole extends PoweredBlockEntity {

    private int hubId = -1;
    private boolean service;
    @Nullable private UUID owner;
    private String ownerName = "";
    private String status = "starting";
    @Nullable private Hubs.Facilities facilities;
    private int lastFuel, lastOxygen;
    private long lastEnergy, energySecond;
    private boolean announced;
    /** The mooring's clearance is checked every 30 s (it loads the chunks out there) and whenever the panel opens. */
    private long mooringChecked = Long.MIN_VALUE;
    private boolean mooringClear;

    public HubConsole(BlockPos pos, BlockState state) {
        super(InfraBlocks.HUB_CONSOLE_BE, pos, state);
    }

    public void placedBy(ServerPlayer player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
    }

    public boolean service() { return service; }
    public String status() { return status; }
    @Nullable public Hubs.Facilities facilities() { return facilities; }
    public int lastFuel() { return lastFuel; }
    public int lastOxygen() { return lastOxygen; }
    public long lastEnergy() { return lastEnergy; }
    @Nullable public UUID owner() { return owner; }

    public Direction facing() {
        return getBlockState().getValue(MachineBlock.FACING);
    }

    @Nullable
    public InfraData.Hub hub() {
        if (!(level instanceof ServerLevel s) || hubId < 0) return null;
        InfraData.Hub h = InfraData.get(s.getServer()).hub(hubId);
        return h != null && h.pos.equals(worldPosition) && h.dimension.equals(s.dimension()) ? h : null;
    }

    public void setService(boolean on) {
        service = on;
        setChanged();
    }

    // ------------------------------------------------------------------ ticking

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if (facilities == null || (level.getGameTime() + pos.asLong()) % 100 == 0) refresh(level, false);
        InfraData.Hub hub = hub();
        VesselRecord moored = hub == null ? null : Hubs.moored(level.getServer(), hub);
        if (hub != null && service && moored != null && Hubs.allows(level.getServer(), hub, moored.owner)) {
            int room = Math.max(0, moored.stats().energyCapacity() - moored.energy);
            int want = Math.min(Hubs.ENERGY_PER_TICK, room);
            if (want > 0 && grid.canDraw(want)) {
                int got = (int) grid.draw(want);
                moored.energy += got;
                energySecond += got;
            }
            if (level.getGameTime() % 20 == 0) {
                int[] moved = Hubs.serviceSecond(level, pos, moored);
                lastFuel = moved[0];
                lastOxygen = moved[1];
                lastEnergy = energySecond;
                energySecond = 0;
            }
        } else if (level.getGameTime() % 20 == 0) {
            lastFuel = lastOxygen = 0;
            lastEnergy = energySecond = 0;
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(hub != null);
    }

    /** Registers the hub if needed and counts its facilities (every 5 s and when the panel opens). */
    public void refresh(ServerLevel level, boolean checkMooring) {
        SpaceData space = SpaceData.get(level.getServer());
        InfraData data = InfraData.get(level.getServer());
        int station = Hubs.stationFor(level, worldPosition);
        InfraData.Hub hub = hub();
        if (station == Hubs.NOT_ORBIT || station == Hubs.NO_STATION) {
            status = station == Hubs.NOT_ORBIT ? "not_orbit" : "no_station";
            if (hub != null) {
                data.removeHub(hub);
                hubId = -1;
            }
            facilities = Hubs.scan(level, worldPosition, facing(), -1, null, false);
            return;
        }
        if (hub == null) {
            InfraData.Hub other = data.hubOfStation(station);
            if (other != null && !(other.pos.equals(worldPosition) && other.dimension.equals(level.dimension()))) {
                status = "duplicate";
                facilities = Hubs.scan(level, worldPosition, facing(), station, null, false);
                return;
            }
            hub = other != null ? other : data.addHub(defaultName(space, station), level.dimension(), worldPosition, facing(), station);
            hub.owner = owner;
            hub.ownerName = ownerName;
            hubId = hub.id;
            setChanged();
            Starhaven.LOG.info("[hub] hub '{}' (#{}) registered at {} {} for station {}", hub.name, hub.id, level.dimension().location(), worldPosition, station);
        }
        if (hub.facing != facing()) hub.facing = facing();
        VesselRecord moored = Hubs.moored(level.getServer(), hub);
        if (moored == null && (checkMooring || level.getGameTime() - mooringChecked >= 600)) {
            mooringChecked = level.getGameTime();
            mooringClear = com.starhaven.odyssey.Odysseys.clear(level, hub.mooring(), hub.mooringYaw(), null);
        }
        facilities = Hubs.scan(level, worldPosition, facing(), station, moored, moored != null || mooringClear);
        boolean was = hub.recognised;
        hub.fuelSeen = facilities.fuel();
        hub.oxygenSeen = facilities.oxygen();
        hub.recognised = facilities.recognised();
        data.touch();
        status = hub.recognised ? "recognised" : "incomplete";
        if (hub.recognised && (!was || !announced)) {
            announced = true;
            for (ServerPlayer p : Capstones.near(level, worldPosition, 24)) {
                Milestones.award(p, "transport_hub");
                if (!was) p.displayClientMessage(Component.translatable("infra.starhaven.hub_recognised", hub.name).withStyle(ChatFormatting.AQUA), false);
            }
        }
    }

    private static String defaultName(SpaceData space, int station) {
        Station s = station >= 0 ? space.station(station) : null;
        return (s == null ? "Hub" : s.name + " Hub");
    }

    /** The register forgets a hub whose console was broken. */
    public void removed() {
        if (!(level instanceof ServerLevel s)) return;
        InfraData.Hub h = hub();
        if (h != null) {
            InfraData.get(s.getServer()).removeHub(h);
            Starhaven.LOG.info("[hub] hub '{}' (#{}) removed", h.name, h.id);
        }
    }

    @Override
    public Component statusLine() {
        InfraData.Hub h = hub();
        Component head = h == null ? Component.translatable("infra.starhaven.hub_status." + status)
            : Component.translatable("infra.starhaven.hub_status_line", h.name, Component.translatable("infra.starhaven.hub_status." + status));
        return head.copy().withStyle(h != null ? ChatFormatting.AQUA : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    void hint(ServerPlayer player) {
        Hints.show(player, "transport_hub");
    }

    // ------------------------------------------------------------------ persistence

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("Hub", hubId);
        tag.putBoolean("Service", service);
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        hubId = tag.contains("Hub") ? tag.getInt("Hub") : -1;
        service = tag.getBoolean("Service");
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
    }
}
