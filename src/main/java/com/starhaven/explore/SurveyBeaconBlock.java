package com.starhaven.explore;

import com.mojang.serialization.MapCodec;
import com.starhaven.guide.Hints;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModSounds;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Survey Beacon: place it to mark a spot (a deposit, a site, the way home). It asks for a name and a lamp colour when
 * placed (right-click to change them) and appears on the HUD compass and the PDA map in this dimension.
 */
public class SurveyBeaconBlock extends BaseEntityBlock {

    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 14, 11);

    public SurveyBeaconBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SurveyBeaconBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level instanceof ServerLevel sl && level.getBlockEntity(pos) instanceof SurveyBeaconBlockEntity b) {
            int n = Waypoints.get(sl).beaconCount() + 1;
            b.set(stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString() : "Beacon " + n, n - 1);
            ModSounds.play(sl, pos, ModSounds.BEACON_PLACE, 0.8f, 1f);
            if (placer instanceof ServerPlayer sp) {
                open(sp, b);
                Hints.show(sp, "beacon");
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof SurveyBeaconBlockEntity b) open(sp, b);
        return InteractionResult.CONSUME;
    }

    private static void open(ServerPlayer player, SurveyBeaconBlockEntity b) {
        ServerPlayNetworking.send(player, new ModNetwork.OpenBeacon(b.getBlockPos(), b.name(), b.colourIndex()));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl) Waypoints.get(sl).removeBeacon(pos);
        super.onRemove(state, level, pos, newState, moved);
    }
}
