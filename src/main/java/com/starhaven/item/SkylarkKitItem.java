package com.starhaven.item;

import com.starhaven.guide.Hints;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.SkylarkEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** Skylark Assembly Kit: right-click open, flat ground to assemble the shuttle there (it needs a 5x5 clear area). */
public class SkylarkKitItem extends Item {

    public SkylarkKitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level) || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (context.getClickedFace() != Direction.UP) {
            player.displayClientMessage(Component.translatable("message.starhaven.kit_ground").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        BlockPos base = context.getClickedPos().above();
        AABB space = new AABB(base).inflate(2, 0, 2).expandTowards(0, 3, 0);
        if (!level.noCollision(space) || !level.getEntitiesOfClass(SkylarkEntity.class, space.inflate(3)).isEmpty()) {
            player.displayClientMessage(Component.translatable("message.starhaven.kit_space").withStyle(ChatFormatting.RED), true);
            return InteractionResult.FAIL;
        }
        SkylarkEntity ship = ModEntities.SKYLARK.create(level);
        if (ship == null) return InteractionResult.FAIL;
        float yaw = Direction.fromYRot(player.getYRot()).toYRot();
        ship.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, yaw, 0);
        if (context.getItemInHand().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
            ship.setCustomName(context.getItemInHand().getHoverName());
        }
        level.addFreshEntity(ship);
        level.playSound(null, base, SoundEvents.ANVIL_PLACE, SoundSource.BLOCKS, 0.8f, 0.8f);
        player.displayClientMessage(Component.translatable("message.starhaven.kit_assembled").withStyle(ChatFormatting.GREEN), false);
        Hints.show(player, "skylark_kit");
        if (!player.getAbilities().instabuild) context.getItemInHand().shrink(1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.starhaven.skylark_kit").withStyle(ChatFormatting.GRAY));
    }
}
