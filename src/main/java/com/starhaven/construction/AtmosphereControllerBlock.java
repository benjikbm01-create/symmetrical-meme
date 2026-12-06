package com.starhaven.construction;

import com.starhaven.block.MachineBlock;
import com.starhaven.habitat.Rooms;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Atmosphere Controller: set it into a wall of a room you built, facing in. Right-click: the Habitat Overview (the
 * room's air, size, purposes, protections, and the way air escapes if it does, shown as a trail of motes).
 */
public class AtmosphereControllerBlock extends MachineBlock {

    public AtmosphereControllerBlock(Properties properties) {
        super(properties, AtmosphereControllerBlockEntity::new, () -> ConstructionContent.ATMOSPHERE_CONTROLLER_BE);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof AtmosphereControllerBlockEntity c) {
            c.check((ServerLevel) level);
            c.showLeak(sp);
            HabitatPanels.open(sp, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this)) ConductingBlock.changed(level, pos);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server
            && level.getBlockEntity(pos) instanceof AtmosphereControllerBlockEntity c) {
            Rooms.forget(server, c.module());
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
