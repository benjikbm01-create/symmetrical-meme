package com.starhaven.machine;

import com.starhaven.block.MachineBlock;
import com.starhaven.power.PowerGrid;
import com.starhaven.power.PowerGrids;
import com.starhaven.power.PowerNode;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Base of every block entity on a power grid. */
public abstract class PoweredBlockEntity extends BlockEntity implements PowerNode, MachineBlock.TickingMachine {

    protected PoweredBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public PowerGrid grid() {
        return PowerGrids.of(level).gridAt((ServerLevel) level, worldPosition);
    }

    @Override
    public final void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        PowerGrid grid = grid();
        grid.beginTick(level.getGameTime());
        tick(level, pos, state, grid);
    }

    protected abstract void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid);

    /** "Grid: +30 E/t · uses 20 E/t · stored 12,000 / 40,000 E" */
    public static MutableComponent gridLine(PowerGrid grid) {
        return Component.translatable("status.starhaven.grid", grid.generation(), grid.consumption(),
            String.format("%,d", grid.stored()), String.format("%,d", grid.capacity())).withStyle(ChatFormatting.GRAY);
    }

    protected void setLit(boolean lit) {
        BlockState state = getBlockState();
        if (state.hasProperty(MachineBlock.LIT) && state.getValue(MachineBlock.LIT) != lit) {
            level.setBlock(worldPosition, state.setValue(MachineBlock.LIT, lit), 3);
        }
    }
}
