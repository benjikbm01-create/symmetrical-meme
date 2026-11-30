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
 * (solar panels, batteries, a fuel cell). Real power: no grid, no charge; the battery never fills by itself.
 */
public class ChargingPadBlockEntity extends PoweredBlockEntity {

    public static final int RATE = 60;
    private long lastDelivered;
    private String status = "idle";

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
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(lastDelivered > 0);
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.charging_pad." + status, RATE)
            .withStyle(status.equals("charging") || status.equals("full") ? ChatFormatting.GREEN : ChatFormatting.GOLD)
            .append("  ").append(gridLine(grid()));
    }
}
