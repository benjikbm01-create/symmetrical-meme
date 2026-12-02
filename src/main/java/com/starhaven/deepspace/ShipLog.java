package com.starhaven.deepspace;

import com.mojang.serialization.MapCodec;
import com.starhaven.advancement.Milestones;
import com.starhaven.discovery.Discoveries;
import com.starhaven.guide.Hints;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A log terminal in a derelict or an abandoned station, still running on its last cell. Right-click to read its record
 * (a title and a few lines in chat): the environmental storytelling of the deep-space places. Nothing is required —
 * no quest, no dialogue; reading counts toward the {@code deep_space_logs} advancement ({@value #FOR_ADVANCEMENT} of
 * {@value #COUNT}). Each record is {@code log.starhaven.deep.<n>.title/.text}; the terminal's {@link #LOG} property
 * names it (set by the site builder). Reading also records {@code deep_log_<n>} with the player's discoveries.
 */
public class ShipLog extends HorizontalDirectionalBlock {

    public static final int COUNT = 21, FOR_ADVANCEMENT = 10;
    public static final IntegerProperty LOG = IntegerProperty.create("log", 0, COUNT - 1);
    public static final MapCodec<ShipLog> CODEC = simpleCodec(ShipLog::new);

    public ShipLog(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOG, 0));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOG);
    }

    public static BlockState of(int log, Direction facing) {
        return DeepSpaceBlocks.SHIP_LOG.defaultBlockState().setValue(LOG, Math.floorMod(log, COUNT)).setValue(FACING, facing);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) read(sp, state.getValue(LOG));
        return InteractionResult.CONSUME;
    }

    /** Shows a record to a player and counts it. */
    public static void read(ServerPlayer player, int log) {
        player.sendSystemMessage(Component.translatable("log.starhaven.deep." + log + ".title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.translatable("log.starhaven.deep." + log + ".text").withStyle(ChatFormatting.GRAY));
        player.level().playSound(null, player.blockPosition(), ModSounds.MACHINE_HUM, SoundSource.BLOCKS, 0.4f, 1.8f);
        Hints.show(player, "ship_log");
        if (Discoveries.unlock(player, "deep_log_" + log)) {
            int read = 0;
            for (int i = 0; i < COUNT; i++) if (Discoveries.knows(player, "deep_log_" + i)) read++;
            if (read >= FOR_ADVANCEMENT) Milestones.award(player, "deep_space_logs");
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(10) != 0) return;
        Direction f = state.getValue(FACING);
        level.addParticle(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5 + f.getStepX() * 0.55, pos.getY() + 0.6,
            pos.getZ() + 0.5 + f.getStepZ() * 0.55, 0, 0, 0);
    }
}
