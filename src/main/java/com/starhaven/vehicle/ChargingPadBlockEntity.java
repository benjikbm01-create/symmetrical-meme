package com.starhaven.vehicle;

import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Vehicle Charging Pad: charges a vehicle standing on or over it at up to 60 E/t, drawn from the grid it touches
 * (solar panels, batteries, a fuel cell). Real power: no grid, no charge; the battery never fills by itself. On an
 * oxygen network (touching an oxygen pipe, tank or habitat hull) it also tops up the vehicle's cab air.
 */
public class ChargingPadBlockEntity extends PoweredBlockEntity implements com.starhaven.oxygen.OxygenNode {

    public static final int RATE = 60;
    private long lastDelivered;
    private String status = "idle";
    private int airDelivered;

    @Override public int o2Stored() { return 0; }
    @Override public int o2Capacity() { return 0; }
    @Override public int o2Take(int amount) { return 0; }
    @Override public int o2Put(int amount) { return 0; }

    public ChargingPadBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHARGING_PAD, pos, state);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        List<VehicleEntity> parked = level.getEntitiesOfClass(VehicleEntity.class, new AABB(pos).inflate(1.5, 0, 1.5).expandTowards(0, 2.5, 0));
        lastDelivered = 0;
        if (parked.isEmpty()) {
            status = "idle";
        } else {
            VehicleEntity v = parked.get(0);
            int want = Math.min(RATE, v.capacity() - v.energy());
            if (want <= 0) {
                status = "full";
            } else {
                long got = grid.draw(want);
                // Stage 6: a pad inside an Odyssey's hangar draws the rest from the ship's battery (moved, at the pad's rate)
                var ship = got < want ? com.starhaven.odyssey.Odysseys.at(level, pos) : null;
                if (ship != null) {
                    int fromShip = (int) Math.min(want - got, ship.energy);
                    ship.energy -= fromShip;
                    got += fromShip;
                }
                if (got > 0) {
                    v.charge((int) got, true);
                    lastDelivered = got;
                    status = "charging";
                    if (level.getGameTime() % 60 == 0) level.playSound(null, pos, ModSounds.ROVER_CHARGE, SoundSource.BLOCKS, 0.4f, 1f);
                    if (level.getGameTime() % 100 == 0 && v.driver() instanceof net.minecraft.server.level.ServerPlayer sp) {
                        com.starhaven.guide.Hints.show(sp, "charging");
                    }
                } else {
                    status = "no_power";
                }
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            airDelivered = 0;
            if (!parked.isEmpty()) {
                var o2 = com.starhaven.oxygen.OxygenGrids.of(level).gridAt(level, pos);
                o2.beginTick(level.getGameTime());
                airDelivered = com.starhaven.oxygen.OxygenTransfers.toReservoir(o2, parked.get(0),
                    com.starhaven.config.StarhavenConfig.DOCK_RATE.get());
            }
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(lastDelivered > 0 || airDelivered > 0);
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.charging_pad." + status, RATE)
            .withStyle(status.equals("charging") || status.equals("full") ? ChatFormatting.GREEN : ChatFormatting.GOLD)
            .append("  ").append(gridLine(grid()))
            .append(airDelivered > 0 ? Component.literal("  ").append(Component.translatable("status.starhaven.charging_pad.air", airDelivered)
                .withStyle(ChatFormatting.AQUA)) : Component.empty());
    }
}
