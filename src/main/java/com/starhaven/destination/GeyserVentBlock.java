package com.starhaven.destination;

import com.mojang.serialization.MapCodec;
import com.starhaven.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Enceladus geyser vent. Every vent erupts for 3 s out of every 20 (phased by position, so a fissure's vents ripple).
 * The plume is client-only particles from a block entity that does nothing on the server and nothing farther than 96
 * blocks from the player, so a fissure field costs nothing on a dedicated server.
 */
public class GeyserVentBlock extends BaseEntityBlock {

    public static final MapCodec<GeyserVentBlock> CODEC = simpleCodec(GeyserVentBlock::new);

    public GeyserVentBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Entity(pos, state);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (!level.isClientSide() || type != ModBlockEntities.GEYSER_VENT) return null;
        return (l, p, s, be) -> clientTick(l, p);
    }

    /** Ticks of the 400-tick cycle at which this vent is erupting (0..59). */
    public static long phase(long gameTime, BlockPos pos) {
        return Math.floorMod(gameTime + (pos.getX() * 31L + pos.getZ() * 17L) * 7, 400);
    }

    /** The plume, set by the client entrypoint (common code must not touch client classes: dedicated servers). */
    public static java.util.function.BiConsumer<Level, BlockPos> clientEffects = (level, pos) -> {};

    private static void clientTick(Level level, BlockPos pos) {
        clientEffects.accept(level, pos);
    }

    public static final class Entity extends BlockEntity {
        public Entity(BlockPos pos, BlockState state) {
            super(ModBlockEntities.GEYSER_VENT, pos, state);
        }
    }
}
