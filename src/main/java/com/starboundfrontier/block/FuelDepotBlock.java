package com.starboundfrontier.block;

import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.travel.FuelDepotRegistry;
import earth.terrarium.adastra.common.tags.ModFluidTags;
import earth.terrarium.common_storage_lib.context.impl.PlayerContext;
import earth.terrarium.common_storage_lib.fluid.FluidApi;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.util.TransferUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class FuelDepotBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Shapes.or(
        Block.box(0, 0, 0, 16, 2, 16),     // skid base
        Block.box(2, 2, 2, 14, 15, 14),    // tank body
        Block.box(5, 15, 5, 11, 16, 11));  // filler cap

    public FuelDepotBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FuelDepotBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != SBBlockEntities.FUEL_DEPOT) return null;
        return (l, p, s, be) -> FuelDepotBlockEntity.serverTick(l, p, s, (FuelDepotBlockEntity) be);
    }

    /** Pour from / fill any fluid container (buckets, Ad Astra tanks, other mods' containers). */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof FuelDepotBlockEntity depot)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        PlayerContext context = PlayerContext.ofHand(player, hand);
        CommonStorage<FluidResource> item = context.find(FluidApi.ITEM);
        if (item == null) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        CommonStorage<FluidResource> tank = depot.tank();
        FluidResource held = item.getResource(0);
        long moved = 0;
        if (!held.isBlank() && held.is(ModFluidTags.FUEL)) {
            moved = TransferUtil.move(item, tank, held, item.getAmount(0), false);
        } else if (!tank.getResource(0).isBlank()) {
            moved = TransferUtil.move(tank, item, tank.getResource(0), tank.getAmount(0), false);
        }
        if (moved > 0) {
            level.playSound(null, pos, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1, 0.8f);
            depot.report();
            showStatus(player, depot);
            return ItemInteractionResult.CONSUME;
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof FuelDepotBlockEntity depot) {
            depot.report();
            showStatus(player, depot);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void showStatus(Player player, FuelDepotBlockEntity depot) {
        FluidResource fluid = depot.fuelResource();
        Component fluidName = fluid.isBlank() ? Component.translatable("message.starbound_frontier.depot.empty")
            : fluid.getType().defaultFluidState().createLegacyBlock().getBlock().getName();
        player.displayClientMessage(Component.translatable("message.starbound_frontier.depot.status",
                String.format("%,d", depot.fuelMb()), String.format("%,d", FuelDepotBlockEntity.CAPACITY_MB), fluidName)
            .withStyle(ChatFormatting.GOLD), true);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel serverLevel) {
            FuelDepotRegistry.get(serverLevel.getServer()).remove(serverLevel, pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof FuelDepotBlockEntity depot ? depot.comparatorSignal() : 0;
    }

    public static long toMb(long platform) {
        return FluidAmounts.toMillibuckets(platform);
    }
}
