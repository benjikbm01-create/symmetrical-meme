package com.starboundfrontier.dock;

import com.starboundfrontier.registry.SBBlockEntities;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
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
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Docking Clamp: the landing pad / docking port for crewed spacecraft. Registered so navigation can offer it as a
 * destination even while unloaded. Holds one spacecraft at a time.
 */
public class DockingClampBlock extends Block implements EntityBlock {

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 4, 16);

    public DockingClampBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DockingClampBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide() || type != SBBlockEntities.DOCKING_CLAMP) return null;
        return (l, p, s, be) -> DockingClampBlockEntity.serverTick(l, p, s, (DockingClampBlockEntity) be);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!(level instanceof ServerLevel server) || !(placer instanceof Player player)) return;
        String name = stack.has(net.minecraft.core.component.DataComponents.CUSTOM_NAME) ? stack.getHoverName().getString()
            : Component.translatable("block.starbound_frontier.docking_clamp").getString() + " " + pos.getX() + ", " + pos.getZ();
        if (level.getBlockEntity(pos) instanceof DockingClampBlockEntity clamp) clamp.setOwner(player.getUUID(), name);
        DockRegistry.get(server.getServer()).put(GlobalPos.of(level.dimension(), pos), player.getUUID(), name);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            GlobalPos key = GlobalPos.of(level.dimension(), pos);
            DockRegistry.Dock dock = DockRegistry.get(server.getServer()).get(key);
            if (dock != null && dock.occupant() != null) {
                SpacecraftRecord ship = SpacecraftRegistry.get(server.getServer()).get(dock.occupant());
                if (ship != null && pos.equals(ship.location().clamp())) {
                    ship.setLocation(new com.starboundfrontier.ship.ShipLocation(com.starboundfrontier.ship.ShipLocation.Status.LANDED,
                        ship.location().dimension(), ship.location().pos(), ship.location().yaw(), null));
                }
            }
            DockRegistry.get(server.getServer()).remove(key);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof DockingClampBlockEntity clamp) {
            DockRegistry.Dock dock = DockRegistry.get(server.getServer()).get(GlobalPos.of(level.dimension(), pos));
            SpacecraftRecord ship = dock == null || dock.occupant() == null ? null : SpacecraftRegistry.get(server.getServer()).get(dock.occupant());
            Component occupant = ship == null || !ship.serviceable()
                ? Component.translatable("message.starbound_frontier.dock.vacant") : ship.displayName();
            player.displayClientMessage(Component.translatable("message.starbound_frontier.dock.status", clamp.dockName(), occupant,
                String.format("%,d", clamp.energyStored()), String.format("%,d", clamp.oxygenMb())).withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** True if no serviceable spacecraft is docked at this clamp. */
    public static boolean isFree(ServerLevel level, BlockPos pos) {
        DockRegistry.Dock dock = DockRegistry.get(level.getServer()).get(GlobalPos.of(level.dimension(), pos));
        if (dock == null || dock.occupant() == null) return true;
        SpacecraftRecord ship = SpacecraftRegistry.get(level.getServer()).get(dock.occupant());
        return ship == null || !pos.equals(ship.location().clamp()) || !ship.location().dimension().equals(level.dimension());
    }

    public static void occupy(ServerLevel level, BlockPos pos, @Nullable SpacecraftRecord ship) {
        DockRegistry.get(level.getServer()).setOccupant(GlobalPos.of(level.dimension(), pos), ship == null ? null : ship.id());
    }

    public static void release(ServerLevel level, BlockPos pos, UUID ship) {
        DockRegistry registry = DockRegistry.get(level.getServer());
        DockRegistry.Dock dock = registry.get(GlobalPos.of(level.dimension(), pos));
        if (dock != null && ship.equals(dock.occupant())) registry.setOccupant(dock.pos(), null);
    }
}
