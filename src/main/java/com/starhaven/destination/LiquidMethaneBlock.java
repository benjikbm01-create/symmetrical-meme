package com.starhaven.destination;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Liquid methane of Titan's lakes: a still, dark amber liquid (a block, not a flowing fluid — it never spreads). You
 * wade through it slowly and sink gently; a Methane Harvester on the shore pumps it into fuel.
 */
public class LiquidMethaneBlock extends HalfTransparentBlock {

    public static final MapCodec<LiquidMethaneBlock> CODEC = simpleCodec(LiquidMethaneBlock::new);

    public LiquidMethaneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HalfTransparentBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        Vec3 v = entity.getDeltaMovement();
        // thick and cold: slow wading, a slow sink instead of a fall
        entity.setDeltaMovement(v.x * 0.55, Math.max(v.y, -0.06) * (v.y > 0 ? 0.8 : 1.0), v.z * 0.55);
        entity.resetFallDistance();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(60) == 0 && level.getBlockState(pos.above()).isAir()) {
            level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + random.nextDouble(), pos.getY() + 1.0, pos.getZ() + random.nextDouble(), 0, 0.02, 0);
        }
    }

    @Override
    protected boolean skipRendering(BlockState state, BlockState adjacent, net.minecraft.core.Direction direction) {
        return adjacent.is(this) || super.skipRendering(state, adjacent, direction);
    }
}
