package com.starhaven.mixin;

import com.starhaven.odyssey.Odysseys;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stage 6: inside an Odyssey only its crew (and up) may place blocks; guests and visitors may not build.
 * Stage 7E: nor inside an active ancient ward.
 * Stage 7G: every block placed from an item is remembered ({@link com.starhaven.automation.PlacedBlocks}), so the
 * Excavator never digs into something someone built.
 */
@Mixin(BlockItem.class)
public abstract class BlockItemPlaceMixin {

    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At("HEAD"), cancellable = true)
    private void starhaven$odysseyCrewOnly(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getLevel().isClientSide() || !(context.getPlayer() instanceof ServerPlayer player)) return;
        // Stage 7E: nothing is built inside an active ward of an ancient ruin (Wards says why)
        if (!com.starhaven.ancient.ruin.Wards.mayChange(player, context.getClickedPos())) {
            cir.setReturnValue(InteractionResult.FAIL);
            return;
        }
        if (Odysseys.mayModify(player, context.getLevel(), context.getClickedPos())) return;
        player.displayClientMessage(Component.translatable("odyssey.starhaven.crew_only_build").withStyle(ChatFormatting.GOLD), true);
        cir.setReturnValue(InteractionResult.FAIL);
    }

    @Inject(method = "place(Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/InteractionResult;", at = @At("RETURN"))
    private void starhaven$rememberPlaced(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (context.getLevel().isClientSide() || !cir.getReturnValue().consumesAction()) return;
        com.starhaven.automation.PlacedBlocks.mark(context.getLevel(), context.getClickedPos());
    }
}
