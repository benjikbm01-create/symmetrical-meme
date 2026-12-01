package com.starhaven.block;

import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.space.Dock;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Docking Port: place it facing an open, flat area (the pad). Spacecraft that choose this dock land on the pad
 * automatically. Name it with an anvil before placing (or in its screen). Right-click for its status screen.
 */
public class DockingPortBlock extends MachineBlock {

    public DockingPortBlock(Properties properties) {
        super(properties, DockingPortBlockEntity::new, () -> ModBlockEntities.DOCKING_PORT);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof DockingPortBlockEntity port) {
            var dock = port.ensureRegistered(stack.has(DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : null);
            if (placer instanceof ServerPlayer owner && dock.owner == null) {
                dock.owner = owner.getUUID();
                dock.ownerName = owner.getGameProfile().getName();
                com.starhaven.space.SpaceData.get(owner.server).touch();
            }
            if (placer instanceof ServerPlayer sp) com.starhaven.guide.Hints.show(sp, "docking_port");
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp) Panels.openDock(sp, pos);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            SpaceData data = SpaceData.get(server.getServer());
            Dock d = data.dockAt(server.dimension(), pos);
            if (d != null) data.removeDock(d);
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
