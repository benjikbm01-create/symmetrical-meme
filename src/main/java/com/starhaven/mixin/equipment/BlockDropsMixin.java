package com.starhaven.mixin.equipment;

import com.starhaven.equipment.EquipmentAbilities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Stage 7D auto-smelting: the drops a tool mines, after the loot table (Fortune) and before they are spawned. */
@Mixin(Block.class)
public abstract class BlockDropsMixin {

    @Inject(method = "getDrops(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;",
        at = @At("RETURN"), cancellable = true)
    private static void starhaven$autoSmelt(BlockState state, ServerLevel level, BlockPos pos, BlockEntity blockEntity, Entity breaker,
                                            ItemStack tool, CallbackInfoReturnable<List<ItemStack>> cir) {
        List<ItemStack> drops = cir.getReturnValue();
        List<ItemStack> smelted = EquipmentAbilities.smelt(drops, level, breaker, tool);
        if (smelted != drops) cir.setReturnValue(smelted);
    }
}
