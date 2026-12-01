package com.starhaven.vehicle;

import com.starhaven.guide.Hints;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/** A vehicle kit: right-click the ground to assemble the vehicle there (it needs room), facing where you look. */
public class VehicleKitItem extends Item {

    private final Supplier<EntityType<? extends VehicleEntity>> type;

    public VehicleKitItem(Supplier<EntityType<? extends VehicleEntity>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        VehicleEntity vehicle = deploy(level, context.getClickedPos().above(), context.getRotation(), type.get(), null);
        if (vehicle == null) {
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(
                Component.translatable("message.starhaven.vehicle_no_room").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        vehicle.setEnergy(vehicle.capacity() / 2);          // delivered half charged
        if (context.getPlayer() instanceof ServerPlayer sp) {
            Hints.show(sp, vehicle.kind() == 0 ? "rover_kit" : vehicle.kind() == 2 ? "submersible_kit" : "exosuit");
            if (!sp.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** Places a vehicle at {@code base} if it fits (one block of tolerance up); loads {@code data} if given. */
    static VehicleEntity deploy(ServerLevel level, BlockPos base, float yaw, EntityType<? extends VehicleEntity> type,
                                net.minecraft.nbt.CompoundTag data) {
        VehicleEntity vehicle = type.create(level);
        if (vehicle == null) return null;
        if (data != null) vehicle.load(data);
        for (int up = 0; up <= 2; up++) {
            Vec3 at = Vec3.atBottomCenterOf(base.above(up));
            AABB box = vehicle.getDimensions(Pose.STANDING).makeBoundingBox(at);
            if (!level.noCollision(vehicle, box)) continue;
            vehicle.moveTo(at.x, at.y, at.z, yaw, 0);
            vehicle.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(vehicle);
            return vehicle;
        }
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.vehicle_kit").withStyle(ChatFormatting.GRAY));
    }
}
