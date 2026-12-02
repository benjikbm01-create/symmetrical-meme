package com.starhaven.deepspace;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import org.jetbrains.annotations.Nullable;

/**
 * The block entity behind every hazard and anomaly of the deep-space places: it runs its block's cycle while the chunk
 * is loaded (nothing happens anywhere nobody is) and acts only on entities within the block's stated radius. The cycle
 * is derived from the game time and the position, so it needs no saved state; the entity only writes its data version.
 */
public class Emitter extends BlockEntity {

    /** The visible phase of a cycle: a hazard about to fire or firing, an anomaly showing itself. */
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public Emitter(BlockPos pos, BlockState state) {
        super(DeepSpaceContent.EMITTER_BE, pos, state);
    }

    /** Ticks into this block's cycle of {@code period} ticks (each block has its own phase). */
    public static int phase(Level level, BlockPos pos, int period) {
        long h = pos.asLong() * 0x9E3779B97F4A7C15L;
        return (int) Math.floorMod(level.getGameTime() + (h >>> 40), period);
    }

    static void run(Level level, BlockPos pos, BlockState state, Emitter be) {
        if (!(level instanceof ServerLevel sl)) return;
        if (state.getBlock() instanceof Behaviour b) b.serverTick(sl, pos, state);
    }

    /** Sets the visible phase (only when it changes: light updates are not free). */
    public static void setActive(ServerLevel level, BlockPos pos, BlockState state, boolean active) {
        if (state.getValue(ACTIVE) != active) level.setBlock(pos, state.setValue(ACTIVE, active), Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }

    /** What a hazard or anomaly block does each tick on the server. */
    public interface Behaviour {
        void serverTick(ServerLevel level, BlockPos pos, BlockState state);
    }

    /** Base of the hazard and anomaly blocks: an {@link #ACTIVE} phase and an {@link Emitter} that ticks it. */
    public abstract static class EmitterBlock extends BaseEntityBlock implements Behaviour {

        protected EmitterBlock(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(ACTIVE, false));
        }

        @Override
        protected abstract MapCodec<? extends BaseEntityBlock> codec();

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(ACTIVE);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Emitter(pos, state);
        }

        @Override
        public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide || type != DeepSpaceContent.EMITTER_BE ? null : (l, p, s, be) -> run(l, p, s, (Emitter) be);
        }
    }
}
