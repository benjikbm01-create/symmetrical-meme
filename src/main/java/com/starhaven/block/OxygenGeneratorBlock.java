package com.starhaven.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/**
 * Oxygen Generator (Stage 7 model): the glass electrolysis cell shows the water really in its tank ({@link #WATER},
 * 0-3) and the display shows its oxygen buffer ({@link #OXYGEN}, 0-3); both are set by the block entity from its
 * contents. Old saves load with both at 0 and are corrected within half a second.
 */
public class OxygenGeneratorBlock extends MachineBlock {

    public static final IntegerProperty WATER = IntegerProperty.create("water", 0, 3);
    public static final IntegerProperty OXYGEN = IntegerProperty.create("oxygen", 0, 3);

    public OxygenGeneratorBlock(Properties properties, BiFunction<BlockPos, BlockState, BlockEntity> factory, Supplier<BlockEntityType<?>> type) {
        super(properties, factory, type);
        registerDefaultState(defaultBlockState().setValue(WATER, 0).setValue(OXYGEN, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATER, OXYGEN);
    }

    /** Level 0-3 of a quantity: 0 only when empty, 3 only when (nearly) full. */
    public static int level(int amount, int capacity) {
        if (amount <= 0 || capacity <= 0) return 0;
        return Math.max(1, Math.min(3, (int) Math.ceil(amount * 3.0 / capacity - 0.05)));
    }

    /** Now and then a puff of gas from the cell's take-off while it splits water (client only, no state). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT) || random.nextInt(3) != 0) return;
        double[] p = MachineShapes.localToWorld(state.getValue(FACING), 5, 16.2, 3.5);
        level.addParticle(ParticleTypes.WHITE_ASH, pos.getX() + p[0], pos.getY() + p[1], pos.getZ() + p[2], 0, 0.02, 0);
    }
}
