package com.starhaven.block;

import com.starhaven.habitat.HabitatManager;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Hydroponic Tray: farmland that never dries out or gets trampled. Ordinary crops (wheat, carrots, potatoes,
 * beetroot) grow on it — on other worlds only inside breathable air (a pressurised habitat or a vessel).
 */
public class HydroponicTrayBlock extends FarmBlock {

    public HydroponicTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MOISTURE, MAX_MOISTURE));
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MOISTURE) != MAX_MOISTURE) level.setBlock(pos, state.setValue(MOISTURE, MAX_MOISTURE), 2);
        // Nutrient-fed roots: crops on a tray get an extra growth chance (still subject to needing air).
        BlockState crop = level.getBlockState(pos.above());
        if (crop.getBlock() instanceof net.minecraft.world.level.block.CropBlock) crop.randomTick(level, pos.above(), random);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // Never turns back into dirt.
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return true;
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, 1.0f, entity.damageSources().fall()); // no trampling
    }

    /** Whether crops at {@code cropPos} have air to grow: a breathable planet, a pressurised habitat or a vessel. */
    public static boolean canGrow(ServerLevel level, BlockPos cropPos) {
        if (Planets.breathable(level) || Planets.isInterior(level)) return true;
        return HabitatManager.get(level).isBreathable(level, cropPos);
    }
}
