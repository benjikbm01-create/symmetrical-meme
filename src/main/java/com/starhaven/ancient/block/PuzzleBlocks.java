package com.starhaven.ancient.block;

import com.mojang.serialization.MapCodec;
import com.starhaven.ancient.AncientItems;
import com.starhaven.ancient.AncientSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * The parts of the ruins' puzzles. Each reports to the {@link MechanismBlockEntity} that lists it; the mechanism decides
 * whether its puzzle is solved and opens its seals. None of them has an item: they exist only where the ruins put them.
 */
public final class PuzzleBlocks {

    private PuzzleBlocks() {}

    /** A sealed door segment: indestructible, opened only by its mechanism (or its guardian's defeat). */
    public static final class Seal extends Block {
        public static final MapCodec<Seal> CODEC = simpleCodec(Seal::new);

        public Seal(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide()) {
                player.displayClientMessage(Component.translatable("ancient.starhaven.seal").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** A dial bearing one of the six glyphs: each use turns it to the next. */
    public static final class Dial extends HorizontalDirectionalBlock {
        public static final MapCodec<Dial> CODEC = simpleCodec(Dial::new);
        public static final IntegerProperty SYMBOL = DecorBlocks.GlyphStone.SYMBOL;

        public Dial(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SYMBOL, 0));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, SYMBOL);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            MechanismBlockEntity mech = MechanismBlockEntity.find((ServerLevel) level, pos);
            if (mech != null && mech.solved()) {
                player.displayClientMessage(Component.translatable("ancient.starhaven.dial_still").withStyle(ChatFormatting.GRAY), true);
                return InteractionResult.CONSUME;
            }
            BlockState next = state.cycle(SYMBOL);
            level.setBlock(pos, next, Block.UPDATE_ALL);
            level.playSound(null, pos, AncientSounds.DIAL, SoundSource.BLOCKS, 0.8f, 0.8f + 0.08f * next.getValue(SYMBOL));
            if (mech != null) mech.partChanged((ServerLevel) level, pos, player);
            return InteractionResult.CONSUME;
        }
    }

    /** A dead power socket: an ancient power cell brings it back. */
    public static final class Socket extends HorizontalDirectionalBlock {
        public static final MapCodec<Socket> CODEC = simpleCodec(Socket::new);
        public static final BooleanProperty CHARGED = BooleanProperty.create("charged");

        public Socket(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CHARGED, false));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, CHARGED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(AncientItems.ANCIENT_POWER_CELL)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (state.getValue(CHARGED)) return ItemInteractionResult.CONSUME;
            if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
            level.setBlock(pos, state.setValue(CHARGED, true), Block.UPDATE_ALL);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            level.playSound(null, pos, AncientSounds.SOCKET, SoundSource.BLOCKS, 1.0f, 1.0f);
            MechanismBlockEntity mech = MechanismBlockEntity.find((ServerLevel) level, pos);
            if (mech != null) mech.partChanged((ServerLevel) level, pos, player);
            return ItemInteractionResult.CONSUME;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && !state.getValue(CHARGED)) {
                player.displayClientMessage(Component.translatable("ancient.starhaven.socket_dark").withStyle(ChatFormatting.AQUA), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    /** A floor tile bearing one of four glyphs; it lights when its mechanism shows a sequence, and listens to footsteps. */
    public static final class Tile extends Block {
        public static final MapCodec<Tile> CODEC = simpleCodec(Tile::new);
        public static final IntegerProperty GLYPH = IntegerProperty.create("glyph", 0, 3);
        public static final BooleanProperty LIT = BooleanProperty.create("lit");

        public Tile(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(GLYPH, 0).setValue(LIT, false));
        }

        @Override
        protected MapCodec<? extends Block> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(GLYPH, LIT);
        }

        /** A footstep's flash fades. */
        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
            if (state.getValue(LIT)) level.setBlock(pos, state.setValue(LIT, false), Block.UPDATE_CLIENTS);
        }

        @Override
        public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (level instanceof ServerLevel sl && entity instanceof ServerPlayer player && !player.isSpectator()) {
                MechanismBlockEntity mech = MechanismBlockEntity.find(sl, pos);
                if (mech != null) mech.stepped(sl, pos, player);
            }
            super.stepOn(level, pos, state, entity);
        }
    }
}
