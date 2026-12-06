package com.starhaven.furniture;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.power.PowerGrid;
import com.starhaven.power.PowerGrids;
import com.starhaven.registry.ModEntities;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/** What furniture does when used. */
public final class Furniture {

    private Furniture() {}

    /**
     * Chairs: sit down (sneak to stand up). {@code cushion} is the top of the seat cushion in blocks above the block's
     * floor; the sitter's hips rest on it (the seat surface of the vehicle seats), facing the way the chair faces, the
     * body held that way so the legs never swing through the backrest (Stage 7; until then the hips sat 2.4 to 3.2
     * texels inside the cushion and the body turned with the head).
     */
    public static void sit(ServerPlayer player, BlockPos pos, double cushion) {
        if (player.isPassenger()) return;
        ServerLevel level = player.serverLevel();
        SeatEntity seat = ModEntities.SEAT.create(level);
        if (seat == null) return;
        BlockState state = level.getBlockState(pos);
        float yaw = state.hasProperty(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)
            ? state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).toYRot() : player.getYRot();
        seat.moveTo(pos.getX() + 0.5, pos.getY() + cushion - SeatEntity.ATTACH, pos.getZ() + 0.5, yaw, 0);
        level.addFreshEntity(seat);
        player.startRiding(seat, true);
    }

    /** Bunk: rest here — sets your respawn point, even in space. */
    public static void rest(ServerPlayer player, BlockPos pos, BlockState state) {
        player.setRespawnPosition(player.level().dimension(), pos.above(), player.getYRot(), true, false);
        player.displayClientMessage(Component.translatable("message.starhaven.bunk_set").withStyle(ChatFormatting.AQUA), true);
        player.level().playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8f, 0.9f);
        if (player.getHealth() < player.getMaxHealth()) player.heal(2);
        com.starhaven.construction.StationServices.rested(player, pos);   // Stage 7H: living quarters
    }

    /** Status display: the habitat (or vessel) and its power grid at a glance. */
    public static void status(ServerPlayer player, BlockPos pos, BlockState state) {
        ServerLevel level = player.serverLevel();
        if (Planets.isInterior(level)) {
            VesselRecord v = SpaceData.get(level.getServer()).vesselByCell(Math.floorDiv(pos.getX(), 128));
            if (v != null) {
                player.displayClientMessage(Component.translatable("status.starhaven.display.vessel", v.name,
                    String.format("%,d", v.energy), String.format("%,d", v.stats().energyCapacity()), v.fuel, v.condition)
                    .withStyle(ChatFormatting.AQUA), false);
                return;
            }
        }
        HabitatManager habitats = HabitatManager.get(level);
        HabitatModule m = null;
        for (BlockPos p : new BlockPos[]{pos, pos.relative(state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING))}) {
            if (m == null) m = habitats.interiorAt(p);
        }
        if (m == null) {
            player.displayClientMessage(Component.translatable("status.starhaven.display.no_habitat").withStyle(ChatFormatting.GOLD), false);
        } else {
            var habitat = habitats.habitat(m);
            HabitatManager.Status s = habitats.status(level, m);
            player.displayClientMessage(Component.translatable("status.starhaven.display.habitat", habitat.size(),
                Component.translatable("habitat.starhaven.status." + s.name().toLowerCase()),
                habitats.oxygen(habitat), habitats.airCapacity(habitat))
                .withStyle(HabitatManager.breathable(s) ? ChatFormatting.GREEN : ChatFormatting.GOLD), false);
        }
        // The wall the display hangs on (hull conducts power) tells us about the habitat's grid.
        BlockPos wall = pos.relative(state.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING).getOpposite());
        PowerGrid grid = PowerGrids.of(level).gridAt(level, wall);
        player.displayClientMessage(com.starhaven.machine.PoweredBlockEntity.gridLine(grid), false);
    }
}
