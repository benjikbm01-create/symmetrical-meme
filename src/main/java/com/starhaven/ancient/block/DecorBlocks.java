package com.starhaven.ancient.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.ancient.ruin.Wards;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The stateful pieces of the ancient building set. In a ruin they are what the ruin made of them (a glyph, a number of
 * marks, a lamp still burning or long dead); built by a player, a click with an empty hand changes them (a glyph stone
 * turns to its next glyph, a marker to its next count, a lamp or conduit on and off) — except inside an active ward,
 * where the ruin's own clues cannot be altered.
 */
public final class DecorBlocks {

    private DecorBlocks() {}

    /** A click that changes the block, unless the block lies in an active ward. */
    static boolean mayCycle(Level level, BlockPos pos, Player player) {
        if (level.isClientSide()) return true;
        return !(player instanceof ServerPlayer sp) || Wards.mayChange(sp, pos);
    }

    /** Carved stone bearing one of the six ancient glyphs. */
    public static final class GlyphStone extends Block {
        public static final MapCodec<GlyphStone> CODEC = simpleCodec(GlyphStone::new);
        public static final IntegerProperty SYMBOL = IntegerProperty.create("symbol", 0, 5);

        public GlyphStone(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(SYMBOL, 0));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(SYMBOL);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!mayCycle(level, pos, player)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(SYMBOL), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** Carved marks: one, two or three dots — the ruins number things with them. */
    public static final class Marker extends Block {
        public static final MapCodec<Marker> CODEC = simpleCodec(Marker::new);
        public static final IntegerProperty COUNT = IntegerProperty.create("count", 1, 3);

        public Marker(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(COUNT, 1));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(COUNT);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!mayCycle(level, pos, player)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(COUNT), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.STONE_HIT, SoundSource.BLOCKS, 0.6f, 1.2f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** A glyph lamp: built ones burn (click to put out or light again); most of those found in ruins are dead. */
    public static final class Lamp extends Block {
        public static final MapCodec<Lamp> CODEC = simpleCodec(Lamp::new);
        public static final BooleanProperty LIT = BooleanProperty.create("lit");

        public Lamp(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LIT, false));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(LIT, true);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!mayCycle(level, pos, player)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(LIT), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.7f, state.getValue(LIT) ? 0.7f : 1.3f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** Stone with a channel of glyph-metal: in the ruins it carries the power a restored mechanism sends to its doors. */
    public static final class Conduit extends Block {
        public static final MapCodec<Conduit> CODEC = simpleCodec(Conduit::new);
        public static final BooleanProperty POWERED = BooleanProperty.create("powered");

        public Conduit(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(POWERED, false));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(POWERED);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!mayCycle(level, pos, player)) return InteractionResult.FAIL;
            if (!level.isClientSide()) {
                level.setBlock(pos, state.cycle(POWERED), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 0.9f);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }
}
