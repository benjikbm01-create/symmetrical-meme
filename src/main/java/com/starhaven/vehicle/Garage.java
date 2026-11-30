package com.starhaven.vehicle;

import com.starhaven.block.InteractiveBlocks;
import com.starhaven.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

import java.util.Comparator;

/**
 * Vehicle garages: a Garage Console on a wall opens the nearest parked vehicle's screen in "garage" mode, where
 * upgrades can be installed or removed and the vehicle can be packed into a transport crate. Charging is done by a
 * Vehicle Charging Pad under the vehicle (see {@link ChargingPadBlockEntity}).
 */
public final class Garage {

    public static final int RANGE = 10;

    private Garage() {}

    public static Block consoleBlock(Block.Properties properties) {
        return new ConsoleBlock(properties);
    }

    /** A wall console; lit while powered on (always, it has its own small cell). */
    public static class ConsoleBlock extends InteractiveBlocks.WallMounted {
        public static final BooleanProperty LIT = BlockStateProperties.LIT;

        public ConsoleBlock(Properties properties) {
            super(properties, Block.box(1, 2, 14, 15, 14, 16), Garage::open);
            registerDefaultState(defaultBlockState().setValue(LIT, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(LIT);
        }
    }

    static void open(ServerPlayer player, BlockPos pos, BlockState state) {
        VehicleEntity vehicle = player.serverLevel().getEntitiesOfClass(VehicleEntity.class, new AABB(pos).inflate(RANGE))
            .stream().min(Comparator.comparingDouble(v -> v.distanceToSqr(pos.getCenter()))).orElse(null);
        if (vehicle == null) {
            player.displayClientMessage(Component.translatable("message.starhaven.garage_empty", RANGE).withStyle(ChatFormatting.GOLD), false);
            return;
        }
        player.openMenu(vehicle);
        com.starhaven.guide.Hints.show(player, "garage");
    }

    /** Is there a Garage Console within reach of the player (garage mode for the vehicle screen)? */
    public static boolean near(Player player) {
        BlockPos p = player.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-RANGE, -4, -RANGE), p.offset(RANGE, 4, RANGE))) {
            if (player.level().getBlockState(q).is(ModBlocks.GARAGE_CONSOLE)) return true;
        }
        return false;
    }
}
