package com.starhaven.block;

import com.starhaven.habitat.HabitatManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** Airlock door: opens by hand like a door; the habitat reacts to it opening and closing (pressure cycling). */
public class AirlockDoorBlock extends DoorBlock {

    public static final BlockSetType AIRLOCK = new BlockSetType("starhaven_airlock", true, false, false,
        BlockSetType.PressurePlateSensitivity.MOBS, SoundType.METAL,
        SoundEvents.IRON_DOOR_CLOSE, SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN,
        SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
        SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);

    public AirlockDoorBlock(Properties properties) {
        super(AIRLOCK, properties);
    }

    @Override
    public void setOpen(@org.jetbrains.annotations.Nullable net.minecraft.world.entity.Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {
        super.setOpen(entity, level, state, pos, open);
        if (level instanceof ServerLevel server) HabitatManager.get(server).onDoorChanged(server, pos);
    }

    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                                   net.minecraft.world.entity.player.Player player,
                                                                   net.minecraft.world.phys.BlockHitResult hit) {
        net.minecraft.world.InteractionResult result = super.useWithoutItem(state, level, pos, player, hit);
        if (level instanceof ServerLevel server) HabitatManager.get(server).onDoorChanged(server, pos);
        return result;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) HabitatManager.get(server).onHullRemoved(pos);
        super.onRemove(state, level, pos, newState, moved);
    }
}
