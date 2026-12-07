package com.starhaven.oxygen;

import com.mojang.serialization.MapCodec;
import com.starhaven.power.PowerGrids;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Oxygen Storage Tank (4,000 O₂) and Large Oxygen Storage Tank (16,000 O₂). Generators on the same network fill it;
 * distributors, refill stations and docks draw from it. Right-click with a portable Oxygen Tank to pour it in,
 * sneak-right-click with one to fill it from the storage, empty hand for the gauge. Broken, it keeps its oxygen.
 */
public class OxygenStorageBlock extends BaseEntityBlock {

    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 0, 4);

    public OxygenStorageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return MapCodec.unit(this);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Batch b03: collides and selects as its delivered model (MachineShapeData; no facing, the model is symmetric). */
    @Override
    protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos,
                                                                 net.minecraft.world.phys.shapes.CollisionContext context) {
        if (shapeKey == null) {
            var key = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getResourceKey(this);
            if (key.isEmpty()) return net.minecraft.world.phys.shapes.Shapes.block();
            String path = key.get().location().getPath();
            shapeKey = com.starhaven.block.MachineShapes.known(path) ? path : "";
        }
        return shapeKey.isEmpty() ? net.minecraft.world.phys.shapes.Shapes.block()
            : com.starhaven.block.MachineShapes.get(shapeKey, net.minecraft.core.Direction.NORTH);
    }

    private volatile String shapeKey;

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OxygenStorageBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable net.minecraft.world.entity.LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.getBlockEntity(pos) instanceof OxygenStorageBlockEntity tank && stack.has(ModDataComponents.O2)) {
            int o = tank.o2Stored();     // re-apply so the gauge shows it
            tank.o2Take(o);
            tank.o2Put(o);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(state.getBlock())) PowerGrids.invalidate(level);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock())) PowerGrids.invalidate(level);
        super.onRemove(state, level, pos, newState, moved);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (Oxygen.capacity(stack) <= 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof OxygenStorageBlockEntity tank)) return ItemInteractionResult.FAIL;
        int moved;
        if (player.isSecondaryUseActive()) {
            int want = Math.min(Oxygen.capacity(stack) - Oxygen.stored(stack), tank.o2Stored());
            moved = tank.o2Take(want);
            Oxygen.setStored(stack, Oxygen.stored(stack) + moved);
        } else {
            int want = Math.min(Oxygen.stored(stack), tank.o2Capacity() - tank.o2Stored());
            moved = tank.o2Put(want);
            Oxygen.setStored(stack, Oxygen.stored(stack) - moved);
        }
        if (moved > 0) ModSounds.play(level, pos, ModSounds.HATCH, 0.4f, player.isSecondaryUseActive() ? 1.6f : 1.2f);
        player.displayClientMessage(Component.translatable(player.isSecondaryUseActive() ? "message.starhaven.o2_storage_drawn" : "message.starhaven.o2_storage_poured",
                moved, String.format("%,d", tank.o2Stored()), String.format("%,d", tank.o2Capacity()))
            .withStyle(moved > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD), true);
        return ItemInteractionResult.CONSUME;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof OxygenStorageBlockEntity tank)) return InteractionResult.PASS;
        OxygenGrid grid = OxygenGrids.of(level).gridAt((ServerLevel) level, pos);
        player.displayClientMessage(Component.translatable("message.starhaven.o2_storage_gauge", String.format("%,d", tank.o2Stored()),
            String.format("%,d", tank.o2Capacity()), String.format("%,d", grid.stored()), Oxygen.time(tank.o2Stored())).withStyle(ChatFormatting.AQUA), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        Integer o2 = stack.get(ModDataComponents.O2);
        if (o2 != null && o2 > 0) tooltip.add(Component.translatable("tooltip.starhaven.o2_stored", String.format("%,d", o2)).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.o2_storage").withStyle(ChatFormatting.GRAY));
    }
}
