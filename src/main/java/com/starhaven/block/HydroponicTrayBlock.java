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

    /** Water from a Water Canister left in the tray's reservoir: each one doubles growth for a while (optional). */
    public static final net.minecraft.world.level.block.state.properties.IntegerProperty WATER =
        net.minecraft.world.level.block.state.properties.IntegerProperty.create("water", 0, 3);

    public HydroponicTrayBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(MOISTURE, MAX_MOISTURE).setValue(WATER, 0));
    }

    @Override
    protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATER);
    }

    /** Fills the reservoir from a canister; false if it is already full. */
    public static boolean water(Level level, BlockPos pos, BlockState state) {
        if (state.getValue(WATER) >= 3) return false;
        level.setBlock(pos, state.setValue(WATER, 3), 2);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.BLOCKS, 0.6f, 1.3f);
        return true;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(MOISTURE) != MAX_MOISTURE) level.setBlock(pos, state = state.setValue(MOISTURE, MAX_MOISTURE), 2);
        // Nutrient-fed roots: crops on a tray get an extra growth chance (still subject to needing air), and a second
        // one while there is water in the reservoir (used up slowly).
        BlockState crop = level.getBlockState(pos.above());
        if (crop.getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
            crop.randomTick(level, pos.above(), random);
            // Stage 7H: a greenhouse room (four trays or more under one roof) gives one more chance
            if (com.starhaven.construction.StationServices.greenhouse(level, pos)
                && level.getBlockState(pos.above()).getBlock() instanceof net.minecraft.world.level.block.CropBlock) {
                level.getBlockState(pos.above()).randomTick(level, pos.above(), random);
            }
            if (state.getValue(WATER) > 0) {
                level.getBlockState(pos.above()).randomTick(level, pos.above(), random);
                if (random.nextInt(4) == 0) level.setBlock(pos, state.setValue(WATER, state.getValue(WATER) - 1), 2);
            }
        }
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
