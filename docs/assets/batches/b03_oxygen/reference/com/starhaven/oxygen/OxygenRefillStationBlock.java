package com.starhaven.oxygen;

import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Suit Refill Station block: right-click fills you up from its oxygen network. */
public class OxygenRefillStationBlock extends MachineBlock {

    public OxygenRefillStationBlock(Properties properties) {
        super(properties, OxygenRefillStationBlockEntity::new, () -> ModBlockEntities.OXYGEN_REFILL_STATION);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof OxygenRefillStationBlockEntity station && player instanceof ServerPlayer sp) {
            sp.displayClientMessage(station.refill((ServerLevel) level, sp), true);
        }
        return InteractionResult.CONSUME;
    }
}
