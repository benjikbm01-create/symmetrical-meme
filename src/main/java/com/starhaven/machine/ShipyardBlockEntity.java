package com.starhaven.machine;

import com.starhaven.block.MachineBlock;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.space.Shipyard;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Shipyard Console: lights up while a spacecraft is docked at its docking port. */
public class ShipyardBlockEntity extends BlockEntity implements MachineBlock.TickingMachine {

    public ShipyardBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHIPYARD, pos, state);
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        if ((level.getGameTime() + pos.asLong()) % 40 != 0) return;
        boolean lit = Shipyard.dockedShip(level, pos) != null;
        if (state.getValue(MachineBlock.LIT) != lit) level.setBlock(pos, state.setValue(MachineBlock.LIT, lit), 3);
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.shipyard").withStyle(ChatFormatting.AQUA);
    }
}
