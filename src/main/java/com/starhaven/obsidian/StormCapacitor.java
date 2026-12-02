package com.starhaven.obsidian;

import com.starhaven.machine.BatteryBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Storm Capacitor (Stage 6F): a bank of storm cells, the high-capacity battery material of Tempest. Stores 400,000 E
 * (ten Batteries, more than three Battery Banks): enough to bank a whole storm's worth of lightning, or to carry a
 * large base through the night. Behaves like every battery on the grid.
 */
public class StormCapacitor extends BatteryBlockEntity {

    public static final long CAPACITY = 400_000;

    public StormCapacitor(BlockPos pos, BlockState state) {
        super(ObsidianContent.STORM_CAPACITOR_BE, pos, state, CAPACITY);
    }
}
