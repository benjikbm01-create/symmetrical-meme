package com.starhaven.oxygen;

import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Suit Refill Station: right-click to fill your spacesuit, Oxygen Tanks and Emergency Shelter Packs from the oxygen
 * network it is connected to (storage tanks, generators). Exactly what goes into the suit leaves the network.
 */
public class OxygenRefillStationBlockEntity extends BlockEntity implements OxygenNode, MachineBlock.TickingMachine {

    private int lastNetwork;
    /** Stage 7J: the refill moment, sent to watching clients as a block event (for the refill animation). */
    private final com.starhaven.machine.BlockEventClock events = new com.starhaven.machine.BlockEventClock();

    public OxygenRefillStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OXYGEN_REFILL_STATION, pos, state);
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        OxygenGrid grid = OxygenGrids.of(level).gridAt(level, pos);
        grid.beginTick(level.getGameTime());
        lastNetwork = grid.stored();
        if (state.hasProperty(MachineBlock.LIT) && state.getValue(MachineBlock.LIT) != lastNetwork > 0) {
            level.setBlock(pos, state.setValue(MachineBlock.LIT, lastNetwork > 0), 3);
        }
    }

    /** Fills the player from the network; returns the message to show. */
    public Component refill(ServerLevel level, ServerPlayer player) {
        OxygenGrid grid = OxygenGrids.of(level).gridAt(level, worldPosition);
        if (Oxygen.totalCapacity(player) == 0 && player.getInventory().items.stream().noneMatch(s -> s.getItem() instanceof com.starhaven.explore.ShelterPackItem)) {
            return Component.translatable("message.starhaven.refill_nothing").withStyle(ChatFormatting.GOLD);
        }
        if (grid.stored() <= 0) {
            return Component.translatable("message.starhaven.refill_empty").withStyle(ChatFormatting.GOLD);
        }
        int moved = OxygenTransfers.toPlayer(grid, player, Integer.MAX_VALUE);
        lastNetwork = grid.stored();
        if (moved <= 0) return Component.translatable("message.starhaven.refill_full", Oxygen.time(Oxygen.total(player))).withStyle(ChatFormatting.GREEN);
        ModSounds.play(level, worldPosition, ModSounds.OXYGEN_REFILL, 0.7f, 1f);
        com.starhaven.machine.BlockEventClock.fire(this, com.starhaven.machine.BlockEventClock.FLASH, Math.min(255, moved / 20));
        com.starhaven.guide.Hints.show(player, "refill_station");
        com.starhaven.advancement.Milestones.award(player, "finite_oxygen");
        return Component.translatable("message.starhaven.refill_done", moved, Oxygen.time(Oxygen.total(player)), String.format("%,d", lastNetwork))
            .withStyle(ChatFormatting.GREEN);
    }

    public com.starhaven.machine.BlockEventClock events() {
        return events;
    }

    @Override
    public boolean triggerEvent(int id, int param) {
        return events.trigger(level, id, param) || super.triggerEvent(id, param);
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.refill_station", String.format("%,d", lastNetwork)).withStyle(ChatFormatting.AQUA);
    }

    @Override public int o2Stored() { return 0; }
    @Override public int o2Capacity() { return 0; }
    @Override public int o2Take(int amount) { return 0; }
    @Override public int o2Put(int amount) { return 0; }
}
