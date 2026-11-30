package com.starhaven.vehicle;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;

import java.util.List;
import java.util.function.Supplier;

/**
 * A vehicle packed into a transport crate at a Garage Console: the crate carries the vehicle's complete state (name,
 * battery, upgrades, cargo), the vehicle itself is gone from the world, so there is always exactly one. Carry it in a
 * spacecraft's hold (or your inventory) and right-click the ground to unpack it.
 */
public class PackedVehicleItem extends Item {

    private final Supplier<EntityType<? extends VehicleEntity>> type;

    public PackedVehicleItem(Supplier<EntityType<? extends VehicleEntity>> type, Properties properties) {
        super(properties);
        this.type = type;
    }

    public static ItemStack pack(VehicleEntity vehicle, Item item) {
        CompoundTag tag = new CompoundTag();
        vehicle.saveWithoutId(tag);
        tag.remove("Pos");
        tag.remove("Motion");
        tag.remove("Passengers");
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        if (vehicle.hasCustomName()) stack.set(DataComponents.CUSTOM_NAME, vehicle.getCustomName());
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)) return InteractionResult.SUCCESS;
        ItemStack stack = context.getItemInHand();
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        VehicleEntity vehicle = VehicleKitItem.deploy(level, context.getClickedPos().above(), context.getRotation(), type.get(),
            data.isEmpty() ? null : data);
        if (vehicle == null) {
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(
                Component.translatable("message.starhaven.vehicle_no_room").withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.FAIL;
        }
        if (context.getPlayer() instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("message.starhaven.vehicle_unpacked", vehicle.getDisplayName())
                .withStyle(ChatFormatting.GREEN), true);
        }
        stack.shrink(1);       // the crate becomes the vehicle again (also in creative: never two of one vehicle)
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (data.contains("Energy")) tooltip.add(Component.translatable("tooltip.starhaven.packed_energy", data.getInt("Energy")).withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.starhaven.packed_vehicle").withStyle(ChatFormatting.GRAY));
    }
}
